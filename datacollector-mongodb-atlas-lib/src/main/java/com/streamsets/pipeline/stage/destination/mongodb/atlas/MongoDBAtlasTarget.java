package com.streamsets.pipeline.stage.destination.mongodb.atlas;

import com.google.common.collect.ImmutableList;
import com.mongodb.MongoBulkWriteException;
import com.mongodb.MongoException;
import com.mongodb.MongoSocketException;
import com.mongodb.MongoTimeoutException;
import com.mongodb.bulk.BulkWriteError;
import com.mongodb.bulk.BulkWriteResult;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.BulkWriteOptions;
import com.mongodb.client.model.DeleteOneModel;
import com.mongodb.client.model.InsertOneModel;
import com.mongodb.client.model.ReplaceOneModel;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.UpdateOneModel;
import com.mongodb.client.model.UpdateOptions;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.ConversionType;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.Converter;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.PathMap;
import com.streamsets.pipeline.lib.mongodb.atlas.config.MongoDBAtlasParameters;
import com.streamsets.pipeline.lib.mongodb.atlas.config.MongoDBErrors;
import com.streamsets.pipeline.lib.mongodb.atlas.resilience.MongoDBAtlasRetryPolicy;
import com.streamsets.pipeline.lib.operation.OperationType;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.common.mongodb.atlas.MongoDBAtlasClientUtils;
import com.streamsets.pipeline.stage.common.mongodb.atlas.MongoDBAtlasErrorInterpreter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MongoDBAtlasTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(MongoDBAtlasTarget.class);
   private final MongoDBAtlasTargetConfigBean configBean;
   private MongoCollection mongoCollection;
   private ErrorRecordHandler errorRecordHandler;
   private Converter bsonConverter;
   private MongoDBAtlasClientUtils atlas;
   private MongoDBAtlasRetryPolicy retryPolicy;
   private final String eventName = "MongoDBAtlas-Write";

   public MongoDBAtlasTarget(MongoDBAtlasTargetConfigBean mongoDBAtlasTargetConfigBean) {
      this.configBean = mongoDBAtlasTargetConfigBean;
      this.retryPolicy = new MongoDBAtlasRetryPolicy("MongoDBAtlas-Write", mongoDBAtlasTargetConfigBean.numberOfRetries, mongoDBAtlasTargetConfigBean.retryInterval);
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      this.configBean.resolvePipelineParameters(this.getContext(), issues);
      if (issues.isEmpty()) {
         this.atlas = MongoDBAtlasClientUtils.create(this.getContext(), this.configBean).initialize(issues);
      }

      if (issues.isEmpty() && this.atlas.getMongoClient() == null) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(MongoDBAtlasParameters.CONNECTION_STRING.group(), MongoDBAtlasParameters.CONNECTION_STRING.toString(), MongoDBErrors.MONGODB_01, new Object[]{this.configBean.connection.connectionString}));
      }

      if (issues.isEmpty()) {
         if (!this.configBean.hasELExpression(MongoDBAtlasParameters.DATABASE) && this.atlas.getMongoDatabase() == null) {
            issues.add(((Target.Context)this.getContext()).createConfigIssue(MongoDBAtlasParameters.DATABASE.group(), MongoDBAtlasParameters.DATABASE.toString(), MongoDBErrors.MONGODB_02, new Object[]{this.configBean.database}));
         } else if (this.atlas.getMongoDatabase() != null && !this.configBean.hasELExpression(MongoDBAtlasParameters.COLLECTION)) {
            this.mongoCollection = this.atlas.getMongoCollection();
            if (this.mongoCollection == null) {
               issues.add(((Target.Context)this.getContext()).createConfigIssue(MongoDBAtlasParameters.COLLECTION.group(), MongoDBAtlasParameters.COLLECTION.toString(), MongoDBErrors.MONGODB_03, new Object[]{this.configBean.collection}));
            }
         }
      }

      if (issues.isEmpty()) {
         this.bsonConverter = Converter.getConverter().setMongoKeys(this.configBean.uniqueKeys);
      }

      return issues;
   }

   public void destroy() {
      if (this.atlas != null) {
         this.atlas.destroy();
      }

      super.destroy();
   }

   public void write(Batch batch) throws StageException {
      if (this.configBean.endpointIsDynamic()) {
         this.writeDynamicParameters(batch);
      } else {
         this.writeFixedParameters(batch);
      }

   }

   private void writeDynamicParameters(Batch batch) throws StageException {
      Iterator records = batch.getRecords();
      HashMap documentListDynamic = new HashMap();
      HashMap recordListDynamic = new HashMap();
      this.configBean.setTimeELNow();

      String key;
      while(records.hasNext() && !((Target.Context)this.getContext()).isStopped()) {
         Record rec = (Record)records.next();

         try {
            String database = this.configBean.resolveELParameter(MongoDBAtlasParameters.DATABASE.toString(), this.configBean.database, rec);
            key = this.configBean.resolveELParameter(MongoDBAtlasParameters.COLLECTION.toString(), this.configBean.collection, rec);
            String namespace = String.join(".", database, key);
            List documentList = (List)documentListDynamic.get(namespace);
            List recordList = (List)recordListDynamic.get(namespace);
            if (documentList == null) {
               LOG.debug("Creating doc list for {}", namespace);
               documentList = new ArrayList();
               documentListDynamic.put(namespace, documentList);
            }

            if (recordList == null) {
               recordList = new ArrayList();
               recordListDynamic.put(namespace, recordList);
            }

            this.handleRecord(rec, (List)documentList, (List)recordList);
         } catch (OnRecordErrorException var12) {
            this.errorRecordHandler.onError(new OnRecordErrorException(rec, var12.getErrorCode(), var12.getParams()));
         } catch (NumberFormatException var13) {
            this.errorRecordHandler.onError(new OnRecordErrorException(rec, MongoDBErrors.MONGODB_13, new Object[]{var13.toString(), var13}));
         }
      }

      Iterator var14 = documentListDynamic.entrySet().iterator();

      while(var14.hasNext()) {
         Map.Entry entry = (Map.Entry)var14.next();
         key = (String)entry.getKey();
         String[] connect = key.split("\\.");
         this.atlas.switchMongoDatabase(connect[0]);
         this.mongoCollection = this.atlas.switchMongoCollection(connect[1]);
         int collSize = ((List)entry.getValue()).size();
         LOG.debug("Writing to collection {} with {} records", key, collSize);
         this.doBulkWrite((List)entry.getValue(), (List)recordListDynamic.get(key));
      }

   }

   private void writeFixedParameters(Batch batch) throws StageException {
      Iterator records = batch.getRecords();
      List documentList = new ArrayList();
      List recordList = new ArrayList();

      while(records.hasNext() && !((Target.Context)this.getContext()).isStopped()) {
         Record rec = (Record)records.next();

         try {
            this.handleRecord(rec, documentList, recordList);
         } catch (UnsupportedOperationException | NumberFormatException var7) {
            this.errorRecordHandler.onError(new OnRecordErrorException(rec, MongoDBErrors.MONGODB_13, new Object[]{var7.toString(), var7}));
         }
      }

      this.doBulkWrite(documentList, recordList);
   }

   void handleRecord(Record rec, List documentList, List recordList) throws NumberFormatException {
      String op = rec.getHeader().getAttribute("sdc.operation.type");
      int opType = op == null ? 1 : Integer.parseInt(op);
      if (opType == 0) {
         throw new OnRecordErrorException(MongoDBErrors.MONGODB_15, new Object[]{rec.getHeader().getSourceId()});
      } else {
         this.processRecord(opType, rec, documentList, recordList);
      }
   }

   void processRecord(int opType, Record rec, List documentList, List recordList) {
      Document document;
      switch (opType) {
         case 1:
            document = this.bsonConverter.from(rec).to(ConversionType.HIERARCHICAL_BSON).convert().asDocument();
            documentList.add(new InsertOneModel(document));
            recordList.add(rec);
            break;
         case 2:
            recordList.add(rec);
            document = this.bsonConverter.from(rec).to(ConversionType.HIERARCHICAL_BSON).convert().asDocument();
            documentList.add(new DeleteOneModel(document));
            break;
         case 3:
         case 4:
            boolean upsert = this.configBean.isUpsert || opType == 4;
            this.validateUniqueKey(opType, rec);
            recordList.add(rec);
            Document filters = this.setFilters(rec);
            List arrayFilters = (List)filters.get("arrayFilters");
            UpdateOptions updateOptions = (new UpdateOptions()).upsert(upsert);
            UpdateOneModel updateOneModel = null;
            if (upsert) {
               Document result = this.findCollection(filters);
               if (result == null) {
                  updateOneModel = this.getUpdateModelWithSet(rec, filters, updateOptions, false);
               } else if (this.neededInsertElementInArray(result, filters)) {
                  if (!arrayFilters.isEmpty()) {
                     this.bsonConverter.putArrayFilters(arrayFilters);
                  }

                  updateOneModel = this.getUpdateModelWithPush(rec, filters, updateOptions);
               }
            }

            if (updateOneModel == null) {
               if (!arrayFilters.isEmpty()) {
                  this.bsonConverter.putArrayFilters(arrayFilters);
               }

               updateOneModel = this.getUpdateModelWithSet(rec, filters, updateOptions, true);
            }

            documentList.add(updateOneModel);
            if (LOG.isDebugEnabled()) {
               LOG.debug("FILTER: {}", updateOneModel.getFilter().toBsonDocument().toJson());
               if (updateOneModel.getOptions().getArrayFilters() != null && !updateOneModel.getOptions().getArrayFilters().isEmpty()) {
                  updateOneModel.getOptions().getArrayFilters().forEach((f) -> {
                     LOG.debug("ARRAY FILTER: {}", f.toBsonDocument().toJson());
                  });
               }

               LOG.debug("UPDATE: {}", updateOneModel.getUpdate() != null && updateOneModel.getUpdate().toBsonDocument() != null ? updateOneModel.getUpdate().toBsonDocument().toJson() : "<none>");
               LOG.debug("{}", updateOneModel);
            }
            break;
         case 5:
         case 6:
         default:
            String err = String.format("%d -> %s", opType, OperationType.getLabelFromIntCode(opType));
            throw new OnRecordErrorException(MongoDBErrors.MONGODB_14, new Object[]{err, rec.getHeader().getSourceId()});
         case 7:
            this.validateUniqueKey(opType, rec);
            recordList.add(rec);
            document = this.bsonConverter.from(rec).to(ConversionType.HIERARCHICAL_BSON).convert().asDocument();
            Document replaceFilters = this.setFilters(rec);
            documentList.add(new ReplaceOneModel((Document)replaceFilters.get("filters"), document, (new ReplaceOptions()).upsert(this.configBean.isUpsert)));
      }

   }

   Document findCollection(Document filters) {
      AtomicReference result = new AtomicReference();

      try {
         this.retryPolicy.retry(() -> {
            result.set((Document)this.atlas.getMongoCollection().find((Bson)filters.get("filters", Document.class)).first());
         });
      } catch (MongoSocketException | MongoTimeoutException var4) {
         throw new StageException(MongoDBErrors.MONGODB_55, new Object[]{"MongoDBAtlas-Write", var4.toString(), var4});
      } catch (Exception var5) {
         throw new StageException(MongoDBErrors.MONGODB_56, new Object[]{"MongoDBAtlas-Write", var5.toString(), var5});
      }

      return (Document)result.get();
   }

   private UpdateOneModel getUpdateModelWithSet(Record rec, Document filters, UpdateOptions updateOptions, boolean applyArrayFilters) {
      if (applyArrayFilters) {
         updateOptions.arrayFilters((List)filters.get("arrayFilters"));
      }

      Document update = this.bsonConverter.from(rec).to(ConversionType.DOT_NOTATION_BSON).convert().asDocument();
      return new UpdateOneModel((Bson)filters.get("filters", Document.class), new Document("$set", update), updateOptions);
   }

   private UpdateOneModel getUpdateModelWithPush(Record rec, Document filters, UpdateOptions updateOptions) {
      Document update = this.getDocumentToInsert(this.bsonConverter.from(rec).to(ConversionType.DOT_NOTATION_BSON).convert().asDocument(), new ArrayList(((Document)filters.get("filters", Document.class)).keySet()));
      return new UpdateOneModel((Bson)filters.get("filters", Document.class), new Document("$push", update), updateOptions);
   }

   private Document getDocumentToInsert(Document doc, List updateFilter) {
      Document valuesToInsert = new Document();
      String[] prefix = new String[1];
      doc.forEach((key, value) -> {
         if (!updateFilter.contains(key)) {
            String reformatKey = this.removeArrayIdentifier(key);
            int indexOfSeparator = reformatKey.indexOf(".");
            prefix[0] = indexOfSeparator == -1 ? key : key.substring(0, indexOfSeparator);
            String finalKey = indexOfSeparator == -1 ? key : reformatKey.substring(indexOfSeparator + 1);
            valuesToInsert.append(finalKey, value);
         }

      });
      return new Document(prefix[0], new Document("$each", ImmutableList.of(valuesToInsert)));
   }

   private String removeArrayIdentifier(String key) {
      String[] fullPathKey = key.split("\\.");
      String reformatKey = fullPathKey[0];

      for(int i = 1; i < fullPathKey.length; ++i) {
         if (!fullPathKey[i].contains("$[")) {
            reformatKey = reformatKey + "." + fullPathKey[i];
         }
      }

      return reformatKey;
   }

   private Map getOriginalKey(Document arrayFilter) {
      Map completeKey = new HashMap();
      String arrayFilterKey = (String)arrayFilter.keySet().iterator().next();
      Iterator var4 = this.configBean.uniqueKeys.iterator();

      String collectionPath;
      do {
         if (!var4.hasNext()) {
            return new HashMap();
         }

         MongoDBAtlasTargetUniqueKeyConfigBean originalUniqueKey = (MongoDBAtlasTargetUniqueKeyConfigBean)var4.next();
         collectionPath = originalUniqueKey.collectionPath;
      } while(!collectionPath.contains("$[") || !collectionPath.contains("$[" + arrayFilterKey.substring(0, arrayFilterKey.indexOf(".")) + "]"));

      completeKey.put(collectionPath, arrayFilter.get(arrayFilterKey));
      return completeKey;
   }

   private boolean neededInsertElementInArray(Document result, Document filters) {
      boolean needInsertIntoArray = true;
      Object r = result;
      List arrayFilters = filters.getList("arrayFilters", Document.class);
      if (arrayFilters.isEmpty()) {
         return false;
      } else {
         Map originalKey;
         String key;
         for(Iterator var6 = arrayFilters.iterator(); var6.hasNext(); needInsertIntoArray = !((List)r).contains(((Document)originalKey.get(key)).get("$eq"))) {
            Document arrayFilter = (Document)var6.next();
            originalKey = this.getOriginalKey(arrayFilter);
            if (originalKey.isEmpty()) {
               return false;
            }

            key = (String)originalKey.keySet().iterator().next();
            String[] keyPath = key.split("\\.");
            String[] var11 = keyPath;
            int var12 = keyPath.length;

            for(int var13 = 0; var13 < var12; ++var13) {
               String path = var11[var13];
               if (!path.contains("$[")) {
                  r = this.getObject(r, path);
               }
            }

            if (r == null) {
               return true;
            }
         }

         return needInsertIntoArray;
      }
   }

   private Object getObject(Object doc, String key) {
      Object result = null;
      if (doc instanceof Document) {
         result = ((Document)doc).get(key);
      } else if (doc instanceof List) {
         List innerList = new ArrayList();
         ((List)doc).forEach((elementArray) -> {
            innerList.add(this.getObject(elementArray, key));
         });
         result = innerList;
      } else if (doc instanceof HashMap) {
         result = ((HashMap)doc).get(key);
      }

      return result;
   }

   void doBulkWrite(List documentList, List recordList) {
      if (!documentList.isEmpty()) {
         try {
            this.retryPolicy.retry(() -> {
               this.performBulkWrite(documentList);
            });
         } catch (MongoBulkWriteException var7) {
            List errors = var7.getWriteErrors();
            Iterator var5 = errors.iterator();

            while(var5.hasNext()) {
               BulkWriteError ex = (BulkWriteError)var5.next();
               this.errorRecordHandler.onError(new OnRecordErrorException((Record)recordList.get(ex.getIndex()), MongoDBErrors.MONGODB_17, new Object[]{ex.getMessage(), ex}));
            }
         } catch (MongoSocketException | MongoTimeoutException var8) {
            throw new StageException(MongoDBErrors.MONGODB_55, new Object[]{"MongoDBAtlas-Write", var8.toString(), var8});
         } catch (MongoException var9) {
            throw MongoDBAtlasErrorInterpreter.getInterpreter().interpret(this.getContext(), this.configBean, var9).asException();
         } catch (Exception var10) {
            throw new StageException(MongoDBErrors.MONGODB_56, new Object[]{"MongoDBAtlas-Write", var10.toString(), var10});
         }
      }

   }

   void performBulkWrite(List documentList) {
      BulkWriteResult bulkWriteResult = this.getMongoCollection().bulkWrite(documentList, (new BulkWriteOptions()).ordered(this.configBean.isOrdered));
      if (bulkWriteResult.wasAcknowledged()) {
         LOG.debug("Wrote batch with {} matched, {} inserts, {} updates, {} modified, and {} deletes", new Object[]{bulkWriteResult.getMatchedCount(), bulkWriteResult.getInsertedCount(), bulkWriteResult.getModifiedCount(), bulkWriteResult.getModifiedCount(), bulkWriteResult.getDeletedCount()});
      }

   }

   void validateUniqueKey(int operation, Record rec) throws OnRecordErrorException {
      String err = String.format("%d -> %s", operation, OperationType.getLabelFromIntCode(operation));
      if (this.bsonConverter.getMongoKeys().isEmpty()) {
         LOG.error(MongoDBErrors.MONGODB_18.getMessage(), err);
         throw new OnRecordErrorException(MongoDBErrors.MONGODB_18, new Object[]{err});
      } else {
         this.bsonConverter.getMongoKeys().forEach((key, uniqueKey) -> {
            PathMap path = uniqueKey.recordPath;
            Field keyVal = this.getKey(rec, path);
            if (Objects.isNull(keyVal)) {
               LOG.error(MongoDBErrors.MONGODB_16.getMessage(), rec.getHeader().getSourceId(), path.asSlashNotation());
               throw new OnRecordErrorException(MongoDBErrors.MONGODB_16, new Object[]{rec.getHeader().getSourceId(), path.asSlashNotation()});
            }
         });
      }
   }

   Document setFilters(Record rec) {
      Document filters = new Document();
      ArrayList arrayFilters = new ArrayList();
      this.bsonConverter.getMongoKeys().forEach((alias, uniqueKey) -> {
         Field keyVal = this.getKey(rec, uniqueKey.recordPath);
         Document filter = new Document("$eq", this.bsonConverter.from(keyVal).to(ConversionType.HIERARCHICAL_BSON).convert().asObject());
         if (uniqueKey.mongoPath.hasArray()) {
            arrayFilters.add(new Document(uniqueKey.mongoPath.getLastIdentifier(), filter));
         } else {
            filters.put(uniqueKey.mongoPath.asDotNotation(), filter);
         }

      });
      Document r = new Document();
      r.put("filters", filters);
      r.put("arrayFilters", arrayFilters);
      return r;
   }

   private Field getKey(Record rec, PathMap path) {
      Field keyVal = rec.get(path.asSlashNotation());
      if (Objects.isNull(keyVal)) {
         Record.Header header = rec.getHeader();
         String headerVal = header.getAttribute(path.asSlashNotation());
         if (Objects.isNull(headerVal)) {
            headerVal = header.getAttribute(path.asDotNotation());
         }

         if (Objects.nonNull(headerVal)) {
            keyVal = Field.create(headerVal);
         }
      }

      return keyVal;
   }

   public void setMongoCollection(MongoCollection mongoCollection) {
      this.mongoCollection = mongoCollection;
   }

   public MongoCollection getMongoCollection() {
      return this.mongoCollection;
   }

   public void setAtlas(MongoDBAtlasClientUtils atlas) {
      this.atlas = atlas;
   }
}
