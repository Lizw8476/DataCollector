package com.streamsets.pipeline.stage.destination.mongodb;

import com.google.common.base.Strings;
import com.mongodb.MongoException;
import com.mongodb.ReadPreference;
import com.mongodb.bulk.BulkWriteResult;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.DeleteOneModel;
import com.mongodb.client.model.InsertOneModel;
import com.mongodb.client.model.ReplaceOneModel;
import com.mongodb.client.model.UpdateOneModel;
import com.mongodb.client.model.UpdateOptions;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.FileRef;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.ext.json.Mode;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactoryBuilder;
import com.streamsets.pipeline.lib.operation.OperationType;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.common.mongodb.Errors;
import com.streamsets.pipeline.stage.common.mongodb.MongoDBManager;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.io.IOUtils;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MongoDBTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(MongoDBTarget.class);
   public static final int DEFAULT_CAPACITY = 1024;
   private final MongoTargetConfigBean mongoTargetConfigBean;
   private MongoDBManager mongoDBManager;
   private MongoCollection mongoCollection;
   private ErrorRecordHandler errorRecordHandler;
   private DataGeneratorFactory generatorFactory;

   public MongoDBTarget(MongoTargetConfigBean mongoTargetConfigBean) {
      this.mongoTargetConfigBean = mongoTargetConfigBean;
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      this.mongoDBManager = this.mongoTargetConfigBean.mongoConfig.getMongoDB(this.getContext(), issues, null, this.mongoTargetConfigBean.writeConcern.getWriteConcern());
      if (!issues.isEmpty()) {
         return issues;
      } else {
         this.mongoCollection = this.mongoDBManager.createCollection(this.getContext(), issues, null, this.mongoTargetConfigBean.writeConcern.getWriteConcern(), this.mongoTargetConfigBean.mongoConfig.database, this.mongoTargetConfigBean.mongoConfig.collection);
         if (!issues.isEmpty()) {
            return issues;
         } else {
            if (!this.mongoTargetConfigBean.improveTypeConversion) {
               DataGeneratorFactoryBuilder builder = new DataGeneratorFactoryBuilder(this.getContext(), DataFormat.JSON.getGeneratorFormat());
               builder.setCharset(StandardCharsets.UTF_8);
               builder.setMode(Mode.MULTIPLE_OBJECTS);
               this.generatorFactory = (DataGeneratorFactory)builder.build();
            }

            return issues;
         }
      }
   }

   public void destroy() {
      IOUtils.closeQuietly(this.mongoDBManager);
      super.destroy();
   }

   public void write(Batch batch) throws StageException {
      Iterator records = batch.getRecords();
      List documentList = new ArrayList();
      List recordList = new ArrayList();

      while(records.hasNext()) {
         Record record = (Record)records.next();

         try {
            Document document;
            if (!this.mongoTargetConfigBean.improveTypeConversion) {
               ByteArrayOutputStream baos = new ByteArrayOutputStream(1024);
               DataGenerator generator = this.generatorFactory.getGenerator(baos);
               generator.write(record);
               generator.close();
               document = Document.parse(baos.toString());
            } else {
               document = this.createDocument(record);
            }

            if (Strings.isNullOrEmpty(record.getHeader().getAttribute("sdc.operation.type"))) {
               LOG.error(Errors.MONGODB_15.getMessage(), record.getHeader().getSourceId());
               throw new OnRecordErrorException(Errors.MONGODB_15, new Object[]{record.getHeader().getSourceId()});
            }

            String operationCode = record.getHeader().getAttribute("sdc.operation.type");
            String operation;
            if (operationCode != null) {
               operation = OperationType.getLabelFromStringCode(operationCode);
            } else {
               operation = record.getHeader().getAttribute("sdc.operation.type");
            }

            if (operation == null) {
               throw new StageException(Errors.MONGODB_15, new Object[]{record.getHeader().getSourceId()});
            }

            switch (operation.toUpperCase()) {
               case "INSERT":
                  documentList.add(new InsertOneModel(document));
                  recordList.add(record);
                  break;
               case "REPLACE":
                  this.validateUniqueKey(operation, record);
                  recordList.add(record);
                  Document replaceKey = new Document();
                  this.mongoTargetConfigBean.uniqueKeyField.forEach((key) -> {
                     replaceKey.put(this.removeAndReplaceSlashes(key), record.get(key).getValue());
                  });
                  documentList.add(new ReplaceOneModel(replaceKey, document, (new UpdateOptions()).upsert(this.mongoTargetConfigBean.isUpsert)));
                  break;
               case "UPDATE":
                  this.validateUniqueKey(operation, record);
                  recordList.add(record);
                  Document updateKey = new Document();
                  this.mongoTargetConfigBean.uniqueKeyField.forEach((key) -> {
                     updateKey.put(this.removeAndReplaceSlashes(key), record.get(key).getValue());
                  });
                  documentList.add(new UpdateOneModel(updateKey, new Document("$set", document), (new UpdateOptions()).upsert(this.mongoTargetConfigBean.isUpsert)));
                  break;
               case "DELETE":
                  recordList.add(record);
                  documentList.add(new DeleteOneModel(document));
                  break;
               default:
                  LOG.error(Errors.MONGODB_14.getMessage(), operation, record.getHeader().getSourceId());
                  throw new StageException(Errors.MONGODB_14, new Object[]{operation, record.getHeader().getSourceId()});
            }
         } catch (StageException | NumberFormatException | IOException var13) {
            this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.MONGODB_13, new Object[]{var13.toString(), var13}));
         }
      }

      if (!documentList.isEmpty()) {
         try {
            BulkWriteResult bulkWriteResult = this.mongoCollection.bulkWrite(documentList);
            if (bulkWriteResult.wasAcknowledged()) {
               LOG.trace("Wrote batch with {} inserts, {} updates and {} deletes", new Object[]{bulkWriteResult.getInsertedCount(), bulkWriteResult.getModifiedCount(), bulkWriteResult.getDeletedCount()});
            }
         } catch (MongoException var14) {
            MongoException e = var14;
            Iterator var19 = recordList.iterator();

            while(var19.hasNext()) {
               Record record = (Record)var19.next();
               this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.MONGODB_17, new Object[]{e.toString(), e}));
            }
         }
      }

   }

   private Document createDocument(Record record) {
      Document document = new Document();
      record.get().getValueAsMap().forEach((key, value) -> {
         document.append(key, this.getFieldValue(value));
      });
      return document;
   }

   private Object getFieldValue(Field value) {
      Object returnObject;
      if (value != null && value.getType() != null && value.getValue() != null) {
         switch (value.getType()) {
            case MAP:
               Map mapObjects = new HashMap();
               value.getValueAsMap().forEach((entryKey, entryValue) -> {
                  mapObjects.put(entryKey, this.getFieldValue(entryValue));
               });
               returnObject = mapObjects;
               break;
            case LIST:
               List listOfObjects = new ArrayList();
               value.getValueAsList().forEach((listValue) -> {
                  listOfObjects.add(this.getFieldValue(listValue));
               });
               returnObject = listOfObjects;
               break;
            case LIST_MAP:
               Map listMapOfObjects = new LinkedHashMap();
               value.getValueAsListMap().forEach((entryKey, entryValue) -> {
                  listMapOfObjects.put(entryKey, this.getFieldValue(entryValue));
               });
               returnObject = listMapOfObjects;
               break;
            case DATE:
               returnObject = value.getValueAsDate();
               break;
            case DATETIME:
               returnObject = value.getValueAsDatetime();
               break;
            case TIME:
               returnObject = value.getValueAsTime();
               break;
            case BOOLEAN:
               returnObject = value.getValueAsBoolean();
               break;
            case CHAR:
               returnObject = value.getValueAsChar();
               break;
            case BYTE:
               returnObject = value.getValueAsByte();
               break;
            case SHORT:
               returnObject = value.getValueAsShort();
               break;
            case INTEGER:
               returnObject = value.getValueAsInteger();
               break;
            case LONG:
               returnObject = value.getValueAsLong();
               break;
            case FLOAT:
               returnObject = value.getValueAsFloat();
               break;
            case DOUBLE:
               returnObject = value.getValueAsDouble();
               break;
            case DECIMAL:
               returnObject = value.getValueAsDecimal();
               break;
            case STRING:
            case ZONED_DATETIME:
               returnObject = value.getValueAsString();
               break;
            case FILE_REF:
               returnObject = value.getValueAsFileRef();
               break;
            case BYTE_ARRAY:
               returnObject = value.getValueAsByteArray();
               break;
            default:
               returnObject = value.getValue();
         }
      } else {
         returnObject = this.getNullFieldValue(value);
      }

      return returnObject;
   }

   private Object getNullFieldValue(Field value) {
      Object returnObject;
      if (value == null) {
         returnObject = null;
      } else if (value.getType() == null) {
         returnObject = null;
      } else {
         switch (value.getType()) {
            case MAP:
            case LIST_MAP:
               returnObject = null;
               break;
            case LIST:
               returnObject = null;
               break;
            case DATE:
            case DATETIME:
            case TIME:
               returnObject = value.getValueAsTime();
               break;
            case BOOLEAN:
               returnObject = null;
               break;
            case CHAR:
               returnObject = null;
               break;
            case BYTE:
               returnObject = null;
               break;
            case SHORT:
               returnObject = null;
               break;
            case INTEGER:
               returnObject = null;
               break;
            case LONG:
               returnObject = null;
               break;
            case FLOAT:
               returnObject = null;
               break;
            case DOUBLE:
               returnObject = null;
               break;
            case DECIMAL:
               returnObject = null;
               break;
            case STRING:
            case ZONED_DATETIME:
               returnObject = null;
               break;
            case FILE_REF:
               returnObject = null;
               break;
            case BYTE_ARRAY:
               returnObject = (byte[])null;
               break;
            default:
               returnObject = null;
         }
      }

      return returnObject;
   }

   private void validateUniqueKey(String operation, Record record) throws OnRecordErrorException {
      if (this.mongoTargetConfigBean.uniqueKeyField != null && !this.mongoTargetConfigBean.uniqueKeyField.isEmpty()) {
         Iterator var3 = this.mongoTargetConfigBean.uniqueKeyField.iterator();

         String keyField;
         do {
            if (!var3.hasNext()) {
               return;
            }

            keyField = (String)var3.next();
         } while(record.has(keyField));

         LOG.error(Errors.MONGODB_16.getMessage(), record.getHeader().getSourceId(), keyField);
         throw new OnRecordErrorException(Errors.MONGODB_16, new Object[]{record.getHeader().getSourceId(), keyField});
      } else {
         LOG.error(Errors.MONGODB_18.getMessage(), operation);
         throw new OnRecordErrorException(Errors.MONGODB_18, new Object[]{operation});
      }
   }

   private String removeAndReplaceSlashes(String uniqueKeyField) {
      String uniqueKey = uniqueKeyField;
      if (uniqueKeyField.startsWith("/")) {
         uniqueKey = uniqueKeyField.substring(1);
      }

      return uniqueKey.replace("/", ".");
   }
}
