package com.streamsets.pipeline.stage.destination.bulkapiv2;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Multimap;
import com.sforce.soap.partner.DescribeSObjectResult;
import com.sforce.soap.partner.Field;
import com.sforce.soap.partner.PartnerConnection;
import com.sforce.ws.ConnectionException;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.config.CsvHeader;
import com.streamsets.pipeline.config.CsvMode;
import com.streamsets.pipeline.config.CsvParser;
import com.streamsets.pipeline.config.CsvRecordType;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorException;
import com.streamsets.pipeline.lib.generator.delimited.DelimitedCharDataGenerator;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.lib.parser.DataParserFactoryBuilder;
import com.streamsets.pipeline.lib.parser.DataParserFormat;
import com.streamsets.pipeline.lib.salesforce.Errors;
import com.streamsets.pipeline.lib.salesforce.ForceUtils;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.JobState;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.Operation;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.companion.InputStreamConsumer;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.UUID;
import org.eclipse.jetty.client.HttpClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Bulk2Writer {
   protected static final TimeZone TZ = TimeZone.getTimeZone("GMT");
   private static final Logger LOG = LoggerFactory.getLogger(Bulk2Writer.class);
   private static final int MAX_BYTES_PER_BATCH = 104857600;
   private static final String ERROR_FIELD = "/sf__Error";
   private static final String ID_FIELD = "/sf__Id";
   protected final HttpClient httpClient;
   protected final Target.Context context;
   protected final Integer timeout;
   final Map fieldMappings;
   final String sObject;
   final PartnerConnection partnerConnection;
   final String apiVersion;
   private final Map opcodeToOperation;
   private final DataParserFactory parserFactory;

   public Bulk2Writer(PartnerConnection partnerConnection, String sObject, Map customMappings, HttpClient httpClient, String apiVersion, Integer timeout, Target.Context context) throws ConnectionException {
      this.opcodeToOperation = ImmutableMap.of(1, Operation.INSERT, 2, Operation.DELETE, 3, Operation.UPDATE, 4, Operation.UPSERT);
      this.partnerConnection = partnerConnection;
      this.sObject = sObject;
      this.httpClient = httpClient;
      this.apiVersion = apiVersion;
      this.context = context;
      this.timeout = timeout;
      this.fieldMappings = new HashMap(customMappings);
      DescribeSObjectResult result = partnerConnection.describeSObject(sObject);
      Field[] var9 = result.getFields();
      int var10 = var9.length;

      for(int var11 = 0; var11 < var10; ++var11) {
         Field field = var9[var11];
         String fieldName = field.getName();
         if (!customMappings.containsKey(fieldName)) {
            this.fieldMappings.put(fieldName, "/" + fieldName);
         }
      }

      DataParserFactoryBuilder builder = new DataParserFactoryBuilder(context, DataParserFormat.DELIMITED);
      this.parserFactory = ((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)builder.setMaxDataLen(1048576)).setMode(CsvMode.CARET_CSV)).setMode(CsvHeader.WITH_HEADER)).setMode(CsvRecordType.LIST_MAP)).setConfig("parser", CsvParser.LEGACY_PARSER.name())).setConfig("parseNull", true)).setConfig("nullConstant", "#N/A")).setConfig("univocityMaxCharsPerColumn", 1048576)).build();
   }

   List writeBatch(String sObjectName, Collection records, Bulk2Target target) throws InterruptedException {
      Iterator batchIterator = records.iterator();
      List errorRecords = new LinkedList();
      Map recordsByOp = new HashMap();

      while(batchIterator.hasNext()) {
         Record record = (Record)batchIterator.next();
         int opCode = ForceUtils.getOperationFromRecord(record, target.conf.defaultOperation, target.conf.unsupportedAction, errorRecords);
         ((List)recordsByOp.computeIfAbsent(opCode, (k) -> {
            return new ArrayList();
         })).add(record);
      }

      List jobs = new ArrayList(recordsByOp.size());
      Iterator var18 = recordsByOp.entrySet().iterator();

      while(var18.hasNext()) {
         Map.Entry entry = (Map.Entry)var18.next();
         List recordList = (List)entry.getValue();
         Operation op = (Operation)this.opcodeToOperation.get(entry.getKey());
         if (op == Operation.DELETE && target.conf.hardDelete) {
            op = Operation.HARD_DELETE;
         }

         if (op != Operation.UPSERT) {
            jobs.add(this.processJob(sObjectName, op, recordList, null));
         } else {
            Multimap partitions = ArrayListMultimap.create();
            Iterator var13 = recordList.iterator();

            while(var13.hasNext()) {
               Record record = (Record)var13.next();
               RecordEL.setRecordInContext(target.externalIdFieldVars, record);

               try {
                  String partitionName = (String)target.externalIdFieldEval.eval(target.externalIdFieldVars, target.conf.externalIdField, String.class);
                  LOG.debug("Expression '{}' is evaluated to '{}' : ", target.conf.externalIdField, partitionName);
                  partitions.put(partitionName, record);
               } catch (ELEvalException var16) {
                  LOG.error("Failed to evaluate expression '{}'", target.conf.externalIdField, var16);
                  errorRecords.add(new OnRecordErrorException(record, var16.getErrorCode(), var16.getParams()));
               }
            }

            var13 = partitions.keySet().iterator();

            while(var13.hasNext()) {
               String externalIdField = (String)var13.next();
               jobs.add(this.processJob(sObjectName, op, recordList, externalIdField));
            }
         }
      }

      var18 = jobs.iterator();

      while(var18.hasNext()) {
         JobRecords jb = (JobRecords)var18.next();
         this.getJobResults(jb, errorRecords);
      }

      return errorRecords;
   }

   private JobRecords processJob(String sObjectName, Operation operation, List records, String externalIdField) throws InterruptedException {
      Bulk2TargetJob job = Bulk2TargetJob.createIngestJob(this.httpClient, this.partnerConnection, this.apiVersion, sObjectName, operation, externalIdField, this.timeout);
      this.uploadJobData(job, records, operation);
      job.close();
      return new JobRecords(job, records);
   }

   private void getJobResults(JobRecords jb, List errorRecords) throws InterruptedException {
      Bulk2TargetJob job = jb.job.awaitIngestCompletion();
      if (job.state != JobState.JobComplete) {
         throw new StageException(Errors.FORCE_13, new Object[]{"Job: " + job.id + ", state: " + job.state + ", " + job.errorMessage});
      } else {
         this.getFailedRecords(jb, errorRecords, job);
      }
   }

   private void getFailedRecords(JobRecords jb, List errors, Bulk2TargetJob job) throws InterruptedException {
      InputStreamConsumer consumer = job.getFailedRecords();

      try {
         this.doGetFailedRecords(jb, errors, job, consumer, false);
      } catch (Exception var9) {
         try {
            this.doGetFailedRecords(jb, errors, job, consumer, true);
         } catch (Exception var8) {
            Record errorRecord = this.context.createRecord(String.format("Non parseable CSV - %s", UUID.randomUUID().toString()));
            errorRecord.set(com.streamsets.pipeline.api.Field.createListMap(new LinkedHashMap()));
            errors.add(new OnRecordErrorException(errorRecord, Errors.FORCE_13, new Object[]{consumer.string == null ? "<No content in input stream>" : consumer.string}));
         }
      }

   }

   private void doGetFailedRecords(JobRecords jb, List errors, Bulk2TargetJob job, InputStreamConsumer consumer, boolean fixit) throws InterruptedException, IOException {
      List localErrors = new ArrayList();
      String idField = null;
      InputStream failedRecords = consumer.reader(fixit);
      DataParser parser = this.parserFactory.getParser("apache", failedRecords, "0");
      Record failedRecord;
      if (job.operation == Operation.INSERT) {
         while((failedRecord = parser.parse()) != null) {
            localErrors.add(new OnRecordErrorException(failedRecord, Errors.FORCE_13, new Object[]{failedRecord.get("/sf__Error")}));
         }
      } else {
         Iterator var11 = this.fieldMappings.entrySet().iterator();

         Map.Entry errorRecord;
         while(var11.hasNext()) {
            errorRecord = (Map.Entry)var11.next();
            if ("Id".equalsIgnoreCase((String)errorRecord.getKey())) {
               idField = (String)errorRecord.getValue();
               break;
            }
         }

         Map idToRecord = new HashMap();
         Iterator var17 = jb.records.iterator();

         while(var17.hasNext()) {
            Record record = (Record)var17.next();
            com.streamsets.pipeline.api.Field fieldId = record.get(idField);
            if (fieldId != null) {
               String fieldIdString = fieldId.getValueAsString();
               if (fieldIdString != null) {
                  idToRecord.put(fieldIdString, record);
               }
            }
         }

         Record errorRecord;
         for(; (failedRecord = parser.parse()) != null; localErrors.add(new OnRecordErrorException(errorRecord, Errors.FORCE_13, new Object[]{failedRecord.get("/sf__Error")}))) {
            errorRecord = null;
            com.streamsets.pipeline.api.Field fieldId = failedRecord.get("/sf__Id");
            if (fieldId == null) {
               errorRecord = failedRecord;
            } else {
               errorRecord = (Record)idToRecord.get(fieldId.getValueAsString());
               if (errorRecord == null) {
                  errorRecord = failedRecord;
               }
            }
         }
      }

      failedRecords.close();
      errors.addAll(localErrors);
   }

   private DataGenerator createDelimitedCharDataGenerator(OutputStreamWriter writer) {
      try {
         return new DelimitedCharDataGenerator(writer, CsvMode.CSV.getFormat().withDelimiter('^'), CsvHeader.WITH_HEADER, "header", "value", null);
      } catch (IOException var3) {
         throw new StageException(Errors.FORCE_14, new Object[]{var3});
      }
   }

   private void uploadJobData(Bulk2TargetJob job, Collection records, Operation op) throws InterruptedException {
      ByteArrayOutputStream baos = new ByteArrayOutputStream();
      OutputStreamWriter writer = new OutputStreamWriter(baos, StandardCharsets.UTF_8);
      DataGenerator gen = this.createDelimitedCharDataGenerator(writer);
      Iterator batchIterator = records.iterator();
      int lastBytes = 0;

      int currentBytes;
      for(currentBytes = 0; batchIterator.hasNext(); lastBytes = currentBytes) {
         Record record = (Record)batchIterator.next();

         try {
            this.writeAndFlushRecord(gen, record, op);
            currentBytes = baos.size();
            if (currentBytes > 104857600) {
               byte[] bytes = new byte[lastBytes];
               baos.write(bytes, 0, lastBytes);
               job.createBatch(bytes);
               baos.reset();
               gen.close();
               gen = this.createDelimitedCharDataGenerator(writer);
               this.writeAndFlushRecord(gen, record, op);
               currentBytes = baos.size();
            }
         } catch (IOException var13) {
            throw new StageException(Errors.FORCE_59, new Object[]{ForceUtils.getExceptionCode(var13), ForceUtils.getExceptionMessage(var13), var13});
         }
      }

      if (currentBytes > 0) {
         byte[] bytes = baos.toByteArray();
         job.createBatch(bytes);
      }

      try {
         gen.close();
      } catch (IOException var12) {
         throw new StageException(Errors.FORCE_59, new Object[]{ForceUtils.getExceptionCode(var12), ForceUtils.getExceptionMessage(var12), var12});
      }
   }

   private boolean isDelete(Operation op) {
      return op == Operation.DELETE || op == Operation.HARD_DELETE;
   }

   private void writeAndFlushRecord(DataGenerator gen, Record record, Operation op) throws IOException, DataGeneratorException {
      Record outRecord = this.context.createRecord(record.getHeader().getSourceId());
      LinkedHashMap map = new LinkedHashMap();
      Iterator var6 = this.fieldMappings.entrySet().iterator();

      while(true) {
         String sFieldName;
         String fieldPath;
         do {
            do {
               if (!var6.hasNext()) {
                  outRecord.set(com.streamsets.pipeline.api.Field.createListMap(map));
                  gen.write(outRecord);
                  gen.flush();
                  return;
               }

               Map.Entry mapping = (Map.Entry)var6.next();
               sFieldName = (String)mapping.getKey();
               fieldPath = (String)mapping.getValue();
            } while(!record.has(fieldPath));
         } while(this.isDelete(op) && !"Id".equalsIgnoreCase(sFieldName));

         com.streamsets.pipeline.api.Field field = record.get(fieldPath);
         if (field.getValue() != null) {
            switch (field.getType()) {
               case DATE:
                  field = com.streamsets.pipeline.api.Field.create(Bulk2Writer.DateTimeFormat.DATE.get().format(field.getValue()));
                  break;
               case TIME:
                  field = com.streamsets.pipeline.api.Field.create(Bulk2Writer.DateTimeFormat.TIME.get().format(field.getValue()));
                  break;
               case DATETIME:
                  field = com.streamsets.pipeline.api.Field.create(Bulk2Writer.DateTimeFormat.DATE_TIME.get().format(field.getValue()));
            }
         } else if (op == Operation.UPDATE || op == Operation.UPSERT) {
            field = com.streamsets.pipeline.api.Field.create("#N/A");
         }

         map.put(sFieldName, field);
      }
   }

   static class JobRecords {
      final Bulk2TargetJob job;
      final Collection records;

      JobRecords(Bulk2TargetJob job, Collection records) {
         this.job = job;
         this.records = records;
      }
   }

   static enum DateTimeFormat {
      DATE("yyyy-MM-dd"),
      TIME("HH:mm:ss"),
      DATE_TIME("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");

      private final String template;

      private DateTimeFormat(String template) {
         this.template = template;
      }

      public SimpleDateFormat get() {
         SimpleDateFormat format = new SimpleDateFormat(this.template);
         format.setTimeZone(Bulk2Writer.TZ);
         return format;
      }

      // $FF: synthetic method
      private static DateTimeFormat[] $values() {
         return new DateTimeFormat[]{DATE, TIME, DATE_TIME};
      }
   }
}
