package com.streamsets.pipeline.stage.destination.mapr;

import com.google.common.annotations.VisibleForTesting;
import com.mapr.org.apache.hadoop.hbase.util.Bytes;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.ext.json.Mode;
import com.streamsets.pipeline.lib.el.ELUtils;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorException;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactoryBuilder;
import com.streamsets.pipeline.lib.generator.DataGeneratorFormat;
import com.streamsets.pipeline.lib.operation.OperationType;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.destination.mapr.loader.MapRJsonDocumentLoader;
import com.streamsets.pipeline.stage.destination.mapr.loader.MapRJsonDocumentLoaderException;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.commons.io.output.ByteArrayOutputStream;
import org.apache.commons.lang3.StringUtils;
import org.ojai.Document;
import org.ojai.exceptions.DecodingException;
import org.ojai.store.DocumentMutation;
import org.ojai.store.exceptions.DocumentExistsException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MapRJsonTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(MapRJsonTarget.class);
   private static final String DOLLAR_BRACE = "${";
   private static final String TABLE_NAME = "mapRJsonConfigBean.tableName";
   private MapRJsonConfigBean mapRJsonConfigBean;
   private ErrorRecordHandler errorRecordHandler;
   private DataGeneratorFactory generatorFactory;
   private ByteArrayOutputStream os = new ByteArrayOutputStream(1048576);
   private Set touchedTables = new HashSet();
   private ELEval tableNameEval;
   private ELVars tableNameVars;
   private String tab;
   private boolean hasEL;

   public MapRJsonTarget(MapRJsonConfigBean mapRJsonConfigBean) {
      this.mapRJsonConfigBean = mapRJsonConfigBean;
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      if (StringUtils.isEmpty(this.mapRJsonConfigBean.tableName)) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.MAPR_JSON.getLabel(), "mapRJsonConfigBean.tableName", Errors.MAPR_JSON_01, new Object[0]));
      } else if (this.mapRJsonConfigBean.tableName.contains("${")) {
         this.hasEL = true;
         this.tableNameEval = ((Target.Context)this.getContext()).createELEval("tableName");
         this.tableNameVars = ((Target.Context)this.getContext()).createELVars();
         ELUtils.validateExpression(this.mapRJsonConfigBean.tableName, this.getContext(), Groups.MAPR_JSON.name(), this.mapRJsonConfigBean.tableName, Errors.MAPR_JSON_16, issues);
      }

      if (StringUtils.isEmpty(this.mapRJsonConfigBean.keyField)) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.MAPR_JSON.getLabel(), "mapRJsonConfigBean.keyField", Errors.MAPR_JSON_08, new Object[0]));
      }

      if (issues.isEmpty()) {
         this.generatorFactory = (DataGeneratorFactory)((DataGeneratorFactoryBuilder)((DataGeneratorFactoryBuilder)((DataGeneratorFactoryBuilder)(new DataGeneratorFactoryBuilder(this.getContext(), DataGeneratorFormat.JSON)).setMode(Mode.MULTIPLE_OBJECTS)).setMaxDataLen(-1)).setCharset(StandardCharsets.UTF_8)).build();
      }

      return issues;
   }

   public void write(Batch batch) throws StageException {
      Iterator iter = batch.getRecords();

      while(iter.hasNext()) {
         Record rec = (Record)iter.next();

         try {
            this.resolveTableName(rec);
            int opType = 1;
            if (rec.getHeader().getAttribute("sdc.operation.type") != null) {
               opType = Integer.valueOf(rec.getHeader().getAttribute("sdc.operation.type"));
            }

            switch (opType) {
               case 1:
                  this.performInsertOperation(rec);
                  break;
               case 2:
                  this.performDeleteOperation(rec);
                  break;
               case 3:
                  this.performUpdateOperation(rec);
                  break;
               default:
                  throw new OnRecordErrorException(Errors.MAPR_JSON_17, new Object[]{OperationType.getLabelFromIntCode(opType), null});
            }
         } catch (OnRecordErrorException var5) {
            this.errorRecordHandler.onError(var5);
         }
      }

      this.flush();
   }

   private void performInsertOperation(Record rec) throws StageException {
      this.os.reset();
      Document document = this.populateDocument(rec);
      this.setId(document, rec);
      this.doInsert(document, rec);
   }

   private void performDeleteOperation(Record rec) throws StageException {
      this.doDelete(rec);
   }

   private void performUpdateOperation(Record rec) throws StageException {
      this.os.reset();
      this.createJson(this.os, rec);
      DocumentMutation document = this.populateDocumentMutation(rec);
      this.doUpdate(document, rec);
   }

   private void resolveTableName(Record rec) throws StageException {
      if (this.hasEL) {
         RecordEL.setRecordInContext(this.tableNameVars, rec);

         try {
            this.tab = (String)this.tableNameEval.eval(this.tableNameVars, this.mapRJsonConfigBean.tableName, String.class);
         } catch (ELEvalException var3) {
            LOG.error(Errors.MAPR_JSON_16.getMessage(), this.mapRJsonConfigBean.tableName, var3);
            throw new OnRecordErrorException(rec, Errors.MAPR_JSON_16, new Object[]{this.mapRJsonConfigBean.tableName, var3});
         }
      } else {
         this.tab = this.mapRJsonConfigBean.tableName;
      }

      this.touchedTables.add(this.tab);
   }

   private void createJson(OutputStream os, Record rec) throws OnRecordErrorException {
      try {
         DataGenerator generator = this.generatorFactory.getGenerator(os);

         try {
            generator.write(rec);
         } catch (Throwable var7) {
            if (generator != null) {
               try {
                  generator.close();
               } catch (Throwable var6) {
                  var7.addSuppressed(var6);
               }
            }

            throw var7;
         }

         if (generator != null) {
            generator.close();
         }

      } catch (DataGeneratorException | IOException var8) {
         LOG.error(Errors.MAPR_JSON_09.getMessage(), var8.toString(), var8);
         throw new OnRecordErrorException(rec, Errors.MAPR_JSON_09, new Object[]{var8.toString(), var8});
      }
   }

   private void setId(Document document, Record rec) throws OnRecordErrorException {
      if (!rec.has(this.mapRJsonConfigBean.keyField)) {
         LOG.error(Errors.MAPR_JSON_15.getMessage(), this.mapRJsonConfigBean.keyField);
         throw new OnRecordErrorException(rec, Errors.MAPR_JSON_15, new Object[]{this.mapRJsonConfigBean.keyField});
      } else {
         Field field = rec.get(this.mapRJsonConfigBean.keyField);
         if (!this.mapRJsonConfigBean.isBinaryRowKey && field.getType() != Type.BYTE_ARRAY) {
            try {
               String str = field.getValueAsString();
               if (StringUtils.isEmpty(str)) {
                  LOG.error(Errors.MAPR_JSON_11.getMessage(), this.mapRJsonConfigBean.keyField);
                  throw new OnRecordErrorException(rec, Errors.MAPR_JSON_11, new Object[]{this.mapRJsonConfigBean.keyField});
               }

               document.setId(str);
            } catch (IllegalArgumentException var5) {
               LOG.error(Errors.MAPR_JSON_13.getMessage(), this.mapRJsonConfigBean.keyField, var5);
               throw new OnRecordErrorException(rec, Errors.MAPR_JSON_13, new Object[]{this.mapRJsonConfigBean.keyField, var5});
            }
         } else {
            try {
               byte[] bArr = convertToByteArray(field, rec);
               document.setId(ByteBuffer.wrap(bArr));
            } catch (IllegalArgumentException var6) {
               LOG.error(Errors.MAPR_JSON_12.getMessage(), new Object[]{this.mapRJsonConfigBean.keyField, field.getType().name(), var6});
               throw new OnRecordErrorException(rec, Errors.MAPR_JSON_12, new Object[]{this.mapRJsonConfigBean.keyField, field.getType().name(), var6});
            }
         }

      }
   }

   @VisibleForTesting
   static byte[] convertToByteArray(Field field, Record rec) throws OnRecordErrorException {
      switch (field.getType()) {
         case DOUBLE:
            return Bytes.toBytes(field.getValueAsDouble());
         case FLOAT:
            return Bytes.toBytes(field.getValueAsFloat());
         case INTEGER:
            return Bytes.toBytes(field.getValueAsInteger());
         case SHORT:
            return Bytes.toBytes(field.getValueAsShort());
         case LONG:
         case DATE:
         case TIME:
         case DATETIME:
            return Bytes.toBytes(field.getValueAsLong());
         case STRING:
            return Bytes.toBytes(field.getValueAsString());
         case BYTE_ARRAY:
            return field.getValueAsByteArray();
         case BOOLEAN:
         case MAP:
         case LIST:
         case LIST_MAP:
         case CHAR:
         case BYTE:
         default:
            throw new OnRecordErrorException(rec, Errors.MAPR_JSON_14, new Object[]{field.getType().name()});
      }
   }

   private Document populateDocument(Record rec) throws OnRecordErrorException {
      try {
         Document document = MapRJsonDocumentLoader.createDocument(rec);
         return document;
      } catch (DecodingException var4) {
         LOG.error(Errors.MAPR_JSON_10.getMessage(), var4.toString(), var4);
         throw new OnRecordErrorException(rec, Errors.MAPR_JSON_10, new Object[]{var4.toString(), var4});
      } catch (IOException var5) {
         LOG.error(Errors.MAPR_JSON_10.getMessage(), var5.toString(), var5);
         throw new OnRecordErrorException(rec, Errors.MAPR_JSON_10, new Object[]{var5.toString(), var5});
      }
   }

   private DocumentMutation populateDocumentMutation(Record rec) throws OnRecordErrorException {
      DocumentMutation documentMutation = MapRJsonDocumentLoader.createDocumentMutation();
      boolean replace = this.mapRJsonConfigBean.setOrReplace == SetOrReplace.REPLACE;
      if (rec != null && (rec.get().getType() == Type.LIST_MAP || rec.get().getType() == Type.MAP)) {
         Map fields = rec.get().getValueAsMap();
         Iterator var5 = fields.entrySet().iterator();

         while(var5.hasNext()) {
            Map.Entry entry = (Map.Entry)var5.next();
            String path = (String)entry.getKey();
            Field field = (Field)entry.getValue();
            if (!((String)entry.getKey()).equals(this.mapRJsonConfigBean.keyField)) {
               switch (field.getType()) {
                  case DOUBLE:
                     double d = field.getValueAsDouble();
                     documentMutation = replace ? documentMutation.setOrReplace(path, d) : documentMutation.set(path, d);
                     break;
                  case FLOAT:
                     float f = field.getValueAsFloat();
                     documentMutation = replace ? documentMutation.setOrReplace(path, f) : documentMutation.set(path, f);
                     break;
                  case INTEGER:
                     int i = field.getValueAsInteger();
                     documentMutation = replace ? documentMutation.setOrReplace(path, i) : documentMutation.set(path, i);
                     break;
                  case SHORT:
                     short s = field.getValueAsShort();
                     documentMutation = replace ? documentMutation.setOrReplace(path, s) : documentMutation.set(path, s);
                     break;
                  case LONG:
                  case DATE:
                  case TIME:
                  case DATETIME:
                     long l = field.getValueAsLong();
                     documentMutation = replace ? documentMutation.setOrReplace(path, l) : documentMutation.set(path, l);
                     break;
                  case STRING:
                     String st = field.getValueAsString();
                     documentMutation = replace ? documentMutation.setOrReplace(path, st) : documentMutation.set(path, st);
                     break;
                  case BYTE_ARRAY:
                     byte[] ba = field.getValueAsByteArray();
                     documentMutation = replace ? documentMutation.setOrReplace(path, ByteBuffer.wrap(ba)) : documentMutation.set(path, ByteBuffer.wrap(ba));
                     break;
                  case BOOLEAN:
                  case MAP:
                  case LIST:
                  case LIST_MAP:
                  case CHAR:
                  case BYTE:
                  default:
                     throw new OnRecordErrorException(rec, Errors.MAPR_JSON_14, new Object[]{field.getType().name()});
               }
            }
         }
      }

      return documentMutation;
   }

   private void doInsert(Document document, Record record) throws StageException {
      if (this.mapRJsonConfigBean.insertOrReplace == InsertOrReplace.REPLACE) {
         try {
            MapRJsonDocumentLoader.commitReplace(this.tab, document, this.mapRJsonConfigBean.createTable);
         } catch (MapRJsonDocumentLoaderException var6) {
            LOG.error(Errors.MAPR_JSON_06.getMessage(), var6.toString(), var6);
            throw new StageException(Errors.MAPR_JSON_06, new Object[]{var6.toString(), var6});
         }
      } else {
         try {
            MapRJsonDocumentLoader.commit(this.tab, document, this.mapRJsonConfigBean.createTable);
         } catch (DocumentExistsException var4) {
            LOG.debug(Errors.MAPR_JSON_07.getMessage(), var4.toString(), var4);
            throw new OnRecordErrorException(record, Errors.MAPR_JSON_07, new Object[]{var4.toString(), var4});
         } catch (MapRJsonDocumentLoaderException var5) {
            LOG.error(Errors.MAPR_JSON_06.getMessage(), var5.toString(), var5);
            throw new StageException(Errors.MAPR_JSON_06, new Object[]{var5.toString(), var5});
         }
      }

   }

   private void doDelete(Record rec) throws StageException {
      if (!rec.has(this.mapRJsonConfigBean.keyField)) {
         LOG.error(Errors.MAPR_JSON_15.getMessage(), this.mapRJsonConfigBean.keyField);
         throw new OnRecordErrorException(rec, Errors.MAPR_JSON_15, new Object[]{this.mapRJsonConfigBean.keyField});
      } else {
         Field field = rec.get(this.mapRJsonConfigBean.keyField);

         try {
            if (!this.mapRJsonConfigBean.isBinaryRowKey && field.getType() != Type.BYTE_ARRAY) {
               String str = field.getValueAsString();
               if (StringUtils.isEmpty(str)) {
                  LOG.error(Errors.MAPR_JSON_11.getMessage(), this.mapRJsonConfigBean.keyField);
                  throw new OnRecordErrorException(rec, Errors.MAPR_JSON_11, new Object[]{this.mapRJsonConfigBean.keyField});
               }

               MapRJsonDocumentLoader.deleteRow(this.tab, str);
            } else {
               MapRJsonDocumentLoader.deleteRow(this.tab, new String(convertToByteArray(field, rec), "UTF-8"));
            }

         } catch (MapRJsonDocumentLoaderException var4) {
            LOG.error(Errors.MAPR_JSON_19.getMessage(), var4.getMessage());
            throw new StageException(Errors.MAPR_JSON_19, new Object[]{var4});
         } catch (UnsupportedEncodingException var5) {
            LOG.error(Errors.MAPR_JSON_12.getMessage(), this.mapRJsonConfigBean.keyField, field.getType().name());
            throw new OnRecordErrorException(rec, Errors.MAPR_JSON_12, new Object[]{this.mapRJsonConfigBean.keyField, field.getType().name()});
         }
      }
   }

   private void doUpdate(DocumentMutation documentMutation, Record rec) throws StageException {
      if (!rec.has(this.mapRJsonConfigBean.keyField)) {
         LOG.error(Errors.MAPR_JSON_15.getMessage(), this.mapRJsonConfigBean.keyField);
         throw new OnRecordErrorException(rec, Errors.MAPR_JSON_15, new Object[]{this.mapRJsonConfigBean.keyField});
      } else {
         Field field = rec.get(this.mapRJsonConfigBean.keyField);

         try {
            if (!this.mapRJsonConfigBean.isBinaryRowKey && field.getType() != Type.BYTE_ARRAY) {
               String str = field.getValueAsString();
               if (StringUtils.isEmpty(str)) {
                  LOG.error(Errors.MAPR_JSON_11.getMessage(), this.mapRJsonConfigBean.keyField);
                  throw new OnRecordErrorException(rec, Errors.MAPR_JSON_11, new Object[]{this.mapRJsonConfigBean.keyField});
               }

               MapRJsonDocumentLoader.commitMutation(this.tab, str, documentMutation);
            } else {
               MapRJsonDocumentLoader.commitMutation(this.tab, new String(convertToByteArray(field, rec), "UTF-8"), documentMutation);
            }

         } catch (MapRJsonDocumentLoaderException var5) {
            LOG.error(Errors.MAPR_JSON_18.getMessage(), var5.getMessage());
            throw new StageException(Errors.MAPR_JSON_18, new Object[]{var5});
         } catch (UnsupportedEncodingException var6) {
            LOG.error(Errors.MAPR_JSON_12.getMessage(), this.mapRJsonConfigBean.keyField, field.getType().name());
            throw new OnRecordErrorException(rec, Errors.MAPR_JSON_12, new Object[]{this.mapRJsonConfigBean.keyField, field.getType().name()});
         }
      }
   }

   private void flush() throws StageException {
      Iterator var1 = this.touchedTables.iterator();

      while(var1.hasNext()) {
         String tab = (String)var1.next();

         try {
            MapRJsonDocumentLoader.flush(tab);
         } catch (MapRJsonDocumentLoaderException var4) {
            LOG.error(Errors.MAPR_JSON_04.getMessage(), tab, var4);
            throw new StageException(Errors.MAPR_JSON_04, new Object[]{tab, var4});
         }
      }

      this.touchedTables.clear();
   }

   public void destroy() {
      MapRJsonDocumentLoader.close();
   }
}
