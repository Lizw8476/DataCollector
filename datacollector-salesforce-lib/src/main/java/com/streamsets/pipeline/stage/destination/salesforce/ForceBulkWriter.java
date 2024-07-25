package com.streamsets.pipeline.stage.destination.salesforce;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Multimap;
import com.sforce.async.AsyncApiException;
import com.sforce.async.BatchInfo;
import com.sforce.async.BatchStateEnum;
import com.sforce.async.BulkConnection;
import com.sforce.async.CSVReader;
import com.sforce.async.ContentType;
import com.sforce.async.JobInfo;
import com.sforce.async.JobStateEnum;
import com.sforce.async.OperationEnum;
import com.sforce.soap.partner.PartnerConnection;
import com.sforce.ws.ConnectionException;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.config.CsvHeader;
import com.streamsets.pipeline.config.CsvMode;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorException;
import com.streamsets.pipeline.lib.generator.delimited.DelimitedCharDataGenerator;
import com.streamsets.pipeline.lib.salesforce.Errors;
import com.streamsets.pipeline.lib.salesforce.ForceUtils;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ForceBulkWriter extends ForceWriter {
   private static final Logger LOG = LoggerFactory.getLogger(ForceBulkWriter.class);
   private static final int MAX_BYTES_PER_BATCH = 10000000;
   private static final int MAX_ROWS_PER_BATCH = 10000;
   private static final String NA = "#N/A";
   private final BulkConnection bulkConnection;
   private final Target.Context context;
   private Map opcodeToOperation;
   private static final TimeZone TZ = TimeZone.getTimeZone("GMT");
   private final SimpleDateFormat datetimeFormat;
   private final SimpleDateFormat dateFormat;
   private final SimpleDateFormat timeFormat;

   public ForceBulkWriter(PartnerConnection partnerConnection, String sObject, Map customMappings, BulkConnection bulkConnection, Target.Context context) throws ConnectionException {
      super(partnerConnection, sObject, customMappings);
      this.opcodeToOperation = ImmutableMap.of(1, OperationEnum.insert, 2, OperationEnum.delete, 3, OperationEnum.update, 4, OperationEnum.upsert);
      this.datetimeFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");
      this.dateFormat = new SimpleDateFormat("yyyy-MM-dd");
      this.timeFormat = new SimpleDateFormat("HH:mm:ss");
      this.bulkConnection = bulkConnection;
      this.context = context;
      this.datetimeFormat.setTimeZone(TZ);
      this.dateFormat.setTimeZone(TZ);
      this.timeFormat.setTimeZone(TZ);
   }

   List writeBatch(String sObjectName, Collection records, ForceTarget target) throws StageException {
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
         OperationEnum op = (OperationEnum)this.opcodeToOperation.get(entry.getKey());
         if (op == OperationEnum.delete && target.conf.hardDelete) {
            op = OperationEnum.hardDelete;
         }

         if (op != OperationEnum.upsert) {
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
                  LOG.error("Failed to evaluate expression '{}' : ", new Object[]{target.conf.externalIdField, var16.toString(), var16});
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
         JobBatches jb = (JobBatches)var18.next();
         this.getJobResults(jb, errorRecords);
      }

      return errorRecords;
   }

   private JobBatches processJob(String sObjectName, OperationEnum operation, List records, String externalIdField) throws StageException {
      try {
         JobInfo job = this.createJob(sObjectName, operation, externalIdField);
         List batchInfoList = this.createBatchesFromRecordCollection(job, records, operation);
         this.closeJob(job.getId());
         return new JobBatches(job, batchInfoList, records);
      } catch (IOException | AsyncApiException var7) {
         throw new StageException(Errors.FORCE_59, new Object[]{ForceUtils.getExceptionCode(var7), ForceUtils.getExceptionMessage(var7), var7});
      }
   }

   private void getJobResults(JobBatches jb, List errorRecords) throws StageException {
      try {
         this.awaitCompletion(jb);
         this.checkResults(jb, errorRecords);
      } catch (IOException | AsyncApiException var4) {
         throw new StageException(Errors.FORCE_59, new Object[]{ForceUtils.getExceptionCode(var4), ForceUtils.getExceptionMessage(var4), var4});
      }
   }

   private JobInfo createJob(String sobjectType, OperationEnum operation, String externalIdField) throws AsyncApiException {
      JobInfo job = new JobInfo();
      job.setObject(sobjectType);
      job.setOperation(operation);
      if (externalIdField != null) {
         job.setExternalIdFieldName(externalIdField);
      }

      job.setContentType(ContentType.CSV);

      try {
         job = this.bulkConnection.createJob(job);
      } catch (AsyncApiException var6) {
         ForceUtils.renewSession(this.bulkConnection, var6);
         job = this.bulkConnection.createJob(job);
      }

      LOG.info("Created Bulk API job {}", job.getId());
      return job;
   }

   private DataGenerator createDelimitedCharDataGenerator(OutputStreamWriter writer) throws StageException {
      try {
         return new DelimitedCharDataGenerator(writer, CsvMode.CSV.getFormat(), CsvHeader.WITH_HEADER, "header", "value", null);
      } catch (IOException var3) {
         throw new StageException(Errors.FORCE_14, new Object[]{var3});
      }
   }

   private List createBatchesFromRecordCollection(JobInfo jobInfo, Collection records, OperationEnum op) throws IOException, AsyncApiException, StageException {
      List batchInfos = new ArrayList();
      ByteArrayOutputStream baos = new ByteArrayOutputStream();
      OutputStreamWriter writer = new OutputStreamWriter(baos, "UTF-8");
      DataGenerator gen = this.createDelimitedCharDataGenerator(writer);
      Iterator batchIterator = records.iterator();
      int lastBytes = 0;
      int currentBytes = false;

      int currentLines;
      for(currentLines = 1; batchIterator.hasNext(); ++currentLines) {
         Record record = (Record)batchIterator.next();
         this.writeAndFlushRecord(gen, record, op);
         int currentBytes = baos.size();
         if (currentBytes > 10000000 || currentLines > 10000) {
            byte[] bytes = baos.toByteArray();
            this.createBatch(bytes, lastBytes, batchInfos, jobInfo);
            baos.reset();
            gen.close();
            gen = this.createDelimitedCharDataGenerator(writer);
            this.writeAndFlushRecord(gen, record, op);
            currentBytes = baos.size();
            currentLines = 1;
         }

         lastBytes = currentBytes;
      }

      if (currentLines > 1) {
         byte[] bytes = baos.toByteArray();
         this.createBatch(bytes, bytes.length, batchInfos, jobInfo);
      }

      gen.close();
      return batchInfos;
   }

   private boolean isDelete(OperationEnum op) {
      return op == OperationEnum.delete || op == OperationEnum.hardDelete;
   }

   private void writeAndFlushRecord(DataGenerator gen, Record record, OperationEnum op) throws IOException, DataGeneratorException {
      Record outRecord = this.context.createRecord(record.getHeader().getSourceId());
      LinkedHashMap map = new LinkedHashMap();
      Iterator var6 = this.fieldMappings.entrySet().iterator();

      while(true) {
         String sFieldName;
         String fieldPath;
         do {
            do {
               if (!var6.hasNext()) {
                  outRecord.set(Field.createListMap(map));
                  gen.write(outRecord);
                  gen.flush();
                  return;
               }

               Map.Entry mapping = (Map.Entry)var6.next();
               sFieldName = (String)mapping.getKey();
               fieldPath = (String)mapping.getValue();
            } while(!record.has(fieldPath));
         } while(this.isDelete(op) && !"Id".equalsIgnoreCase(sFieldName));

         Field field = record.get(fieldPath);
         if (field.getValue() == null && (op == OperationEnum.update || op == OperationEnum.upsert)) {
            field = Field.create("#N/A");
         }

         switch (field.getType()) {
            case DATE:
               map.put(sFieldName, field.getValue() == null ? Field.create(Type.STRING, null) : Field.create(this.dateFormat.format(field.getValue())));
               break;
            case TIME:
               map.put(sFieldName, field.getValue() == null ? Field.create(Type.STRING, null) : Field.create(this.timeFormat.format(field.getValue())));
               break;
            case DATETIME:
               map.put(sFieldName, field.getValue() == null ? Field.create(Type.STRING, null) : Field.create(this.datetimeFormat.format(field.getValue())));
               break;
            default:
               map.put(sFieldName, field);
         }
      }
   }

   private void createBatch(byte[] bytes, int count, List batchInfos, JobInfo jobInfo) throws AsyncApiException {
      try {
         this.createBatchInternal(bytes, count, batchInfos, jobInfo);
      } catch (AsyncApiException var6) {
         ForceUtils.renewSession(this.bulkConnection, var6);
         this.createBatchInternal(bytes, count, batchInfos, jobInfo);
      }

   }

   private void createBatchInternal(byte[] bytes, int count, List batchInfos, JobInfo jobInfo) throws AsyncApiException {
      BatchInfo batchInfo = this.bulkConnection.createBatchFromStream(jobInfo, new ByteArrayInputStream(bytes, 0, count));
      LOG.info("Wrote Bulk API batch: {}", batchInfo);
      batchInfos.add(batchInfo);
   }

   private void closeJob(String jobId) throws AsyncApiException {
      JobInfo job = new JobInfo();
      job.setId(jobId);
      job.setState(JobStateEnum.Closed);

      try {
         this.bulkConnection.updateJob(job);
      } catch (AsyncApiException var4) {
         ForceUtils.renewSession(this.bulkConnection, var4);
         this.bulkConnection.updateJob(job);
      }

   }

   private void awaitCompletion(JobBatches jb) throws AsyncApiException {
      long sleepTime = 0L;
      Set incomplete = new HashSet();
      Iterator statusList = jb.batchInfoList.iterator();

      while(statusList.hasNext()) {
         BatchInfo bi = (BatchInfo)statusList.next();
         incomplete.add(bi.getId());
      }

      while(!incomplete.isEmpty()) {
         try {
            Thread.sleep(sleepTime);
         } catch (InterruptedException var11) {
         }

         LOG.info("Awaiting Bulk API results... {}", incomplete.size());
         sleepTime = 1000L;
         statusList = null;

         BatchInfo[] statusList;
         try {
            statusList = this.bulkConnection.getBatchInfoList(jb.job.getId()).getBatchInfo();
         } catch (AsyncApiException var10) {
            ForceUtils.renewSession(this.bulkConnection, var10);
            statusList = this.bulkConnection.getBatchInfoList(jb.job.getId()).getBatchInfo();
         }

         BatchInfo[] var13 = statusList;
         int var7 = statusList.length;

         for(int var8 = 0; var8 < var7; ++var8) {
            BatchInfo b = var13[var8];
            if ((b.getState() == BatchStateEnum.Completed || b.getState() == BatchStateEnum.Failed) && incomplete.remove(b.getId())) {
               LOG.info("Batch status: {}", b);
            }
         }
      }

   }

   private void checkResults(JobBatches jb, List errorRecords) throws AsyncApiException, IOException {
      Record[] recordArray = (Record[])jb.records.toArray(new Record[0]);
      int recordIndex = 0;
      Iterator var5 = jb.batchInfoList.iterator();

      while(var5.hasNext()) {
         BatchInfo b = (BatchInfo)var5.next();
         CSVReader rdr = null;

         try {
            rdr = new CSVReader(this.bulkConnection.getBatchResultStream(jb.job.getId(), b.getId()));
         } catch (AsyncApiException var15) {
            ForceUtils.renewSession(this.bulkConnection, var15);
            rdr = new CSVReader(this.bulkConnection.getBatchResultStream(jb.job.getId(), b.getId()));
         }

         List resultHeader = rdr.nextRecord();

         ArrayList row;
         for(int resultCols = resultHeader.size(); (row = rdr.nextRecord()) != null; ++recordIndex) {
            Map resultInfo = new HashMap();

            for(int i = 0; i < resultCols; ++i) {
               resultInfo.put((String)resultHeader.get(i), (String)row.get(i));
            }

            boolean success = Boolean.parseBoolean((String)resultInfo.get("Success"));
            String error = (String)resultInfo.get("Error");
            if (!success) {
               Record record = recordArray[recordIndex];
               errorRecords.add(new OnRecordErrorException(record, Errors.FORCE_11, new Object[]{record.getHeader().getSourceId(), error}));
            }
         }
      }

   }

   class JobBatches {
      final JobInfo job;
      final List batchInfoList;
      final Collection records;

      JobBatches(JobInfo job, List batchInfoList, Collection records) {
         this.job = job;
         this.batchInfoList = batchInfoList;
         this.records = records;
      }
   }
}
