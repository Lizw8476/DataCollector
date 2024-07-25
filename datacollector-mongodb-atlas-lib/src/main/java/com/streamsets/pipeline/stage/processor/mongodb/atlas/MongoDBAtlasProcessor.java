package com.streamsets.pipeline.stage.processor.mongodb.atlas;

import com.google.common.cache.LoadingCache;
import com.mongodb.MongoSocketException;
import com.mongodb.MongoTimeoutException;
import com.mongodb.client.MongoCollection;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.lib.cache.CacheCleaner;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.ConversionType;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.Converter;
import com.streamsets.pipeline.lib.mongodb.atlas.config.MongoDBAtlasParameters;
import com.streamsets.pipeline.lib.mongodb.atlas.config.MongoDBErrors;
import com.streamsets.pipeline.lib.mongodb.atlas.resilience.MongoDBAtlasRetryPolicy;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.common.mongodb.atlas.MongoDBAtlasClientUtils;
import com.streamsets.pipeline.stage.processor.kv.LookupUtils;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MongoDBAtlasProcessor extends SingleLaneRecordProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(MongoDBAtlasProcessor.class);
   private final MongoDBAtlasProcessorConfigBean configBean;
   private ErrorRecordHandler errorRecordHandler;
   private MongoCollection mongoCollection;
   private LoadingCache cache;
   private CacheCleaner cacheCleaner;
   protected Converter bsonConverter;
   private MongoDBAtlasClientUtils atlas;
   private MongoDBAtlasRetryPolicy retryPolicy;
   private final String eventName = "MongoDBAtlas-Lookup";
   private final int cacheTimeout = 600000;

   protected MongoDBAtlasProcessor(MongoDBAtlasProcessorConfigBean config) {
      this.configBean = config;
      this.retryPolicy = new MongoDBAtlasRetryPolicy("MongoDBAtlas-Lookup", config.numberOfRetries, config.retryInterval);
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler(this.getProcessorContext());
      this.configBean.resolvePipelineParameters(this.getProcessorContext(), issues);
      if (issues.isEmpty()) {
         this.atlas = MongoDBAtlasClientUtils.create(this.getProcessorContext(), this.configBean).initialize(issues);
      }

      if (issues.isEmpty() && this.atlas.getMongoClient() == null) {
         issues.add(this.getProcessorContext().createConfigIssue(MongoDBAtlasParameters.CONNECTION_STRING.group(), MongoDBAtlasParameters.CONNECTION_STRING.toString(), MongoDBErrors.MONGODB_01, new Object[]{this.configBean.connection.connectionString}));
      }

      if (issues.isEmpty()) {
         if (!this.configBean.hasELExpression(MongoDBAtlasParameters.DATABASE) && this.atlas.getMongoDatabase() == null) {
            issues.add(this.getProcessorContext().createConfigIssue(MongoDBAtlasParameters.DATABASE.group(), MongoDBAtlasParameters.DATABASE.toString(), MongoDBErrors.MONGODB_02, new Object[]{this.configBean.database}));
         } else if (this.atlas.getMongoDatabase() != null && !this.configBean.hasELExpression(MongoDBAtlasParameters.COLLECTION)) {
            this.mongoCollection = this.atlas.getMongoCollection();
            if (this.mongoCollection == null) {
               issues.add(this.getProcessorContext().createConfigIssue(MongoDBAtlasParameters.COLLECTION.group(), MongoDBAtlasParameters.COLLECTION.toString(), MongoDBErrors.MONGODB_03, new Object[]{this.configBean.collection}));
            }
         }
      }

      if (issues.isEmpty() && (this.configBean.fieldMapping.isEmpty() || ((MongoDBAtlasFieldColumnMapping)this.configBean.fieldMapping.get(0)).sdcField.isEmpty() || ((MongoDBAtlasFieldColumnMapping)this.configBean.fieldMapping.get(0)).keyName.isEmpty())) {
         issues.add(this.getProcessorContext().createConfigIssue(MongoDBAtlasParameters.FIELD_MAPPING.group(), MongoDBAtlasParameters.FIELD_MAPPING.toString(), MongoDBErrors.MONGODB_41, new Object[]{MongoDBErrors.MONGODB_41.getMessage()}));
      }

      if (issues.isEmpty()) {
         this.bsonConverter = Converter.getConverter().to(ConversionType.SDC_RECORD);
         MongoDBAtlasLookupLoader lookupLoader = new MongoDBAtlasLookupLoader(this.mongoCollection, this.bsonConverter);
         this.cache = LookupUtils.buildCache(lookupLoader, this.configBean.cacheConfig);
         this.cacheCleaner = new CacheCleaner(this.cache, "MongoDBAtlasProcessor", 600000L);
      }

      return issues;
   }

   public void process(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      if (!batch.getRecords().hasNext()) {
         this.cacheCleaner.periodicCleanUp();
      }

      super.process(batch, batchMaker);
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      Document query = new Document();
      Iterator var4 = this.configBean.fieldMapping.iterator();

      while(var4.hasNext()) {
         MongoDBAtlasFieldColumnMapping mapping = (MongoDBAtlasFieldColumnMapping)var4.next();
         if (record.has(mapping.sdcField) && record.get(mapping.sdcField) != null) {
            query.append(mapping.keyName, record.get(mapping.sdcField).getValue());
         }
      }

      if (query.isEmpty()) {
         throw new OnRecordErrorException(MongoDBErrors.MONGODB_42, new Object[]{record});
      } else {
         try {
            this.retryPolicy.retry(() -> {
               this.executeQuery(query, record, batchMaker);
            });
         } catch (MongoSocketException | MongoTimeoutException var6) {
            throw new StageException(MongoDBErrors.MONGODB_55, new Object[]{"MongoDBAtlas-Lookup", var6.toString(), var6});
         } catch (Exception var7) {
            throw new StageException(MongoDBErrors.MONGODB_56, new Object[]{"MongoDBAtlas-Lookup", var7.toString(), var7});
         }
      }
   }

   public void executeQuery(Document query, Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) {
      Optional entry = Optional.empty();

      try {
         entry = (Optional)this.cache.get(query);
      } catch (Exception var6) {
         this.errorRecordHandler.onError(new OnRecordErrorException(record, MongoDBErrors.MONGODB_06, new Object[]{this.mongoCollection.getNamespace().getCollectionName(), var6.getCause()}));
      }

      if (entry.isPresent()) {
         this.insertEntryIntoRecord(entry, record, batchMaker);
      } else {
         this.missingValuesBehaviour(query, record, batchMaker);
      }

   }

   private void insertEntryIntoRecord(Optional entry, Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) {
      List values = (List)entry.get();
      switch (this.configBean.multipleValuesBehavior) {
         case FIRST_ONLY:
            this.setFieldsInRecord(record, (Map)values.get(0));
            batchMaker.addRecord(record);
            return;
         case SPLIT_INTO_MULTIPLE_RECORDS:
            int i = 0;
            Iterator var6 = values.iterator();

            while(var6.hasNext()) {
               Map lookupItem = (Map)var6.next();
               Record newRecord = this.getProcessorContext().cloneRecord(record, String.valueOf(i++));
               this.setFieldsInRecord(newRecord, lookupItem);
               batchMaker.addRecord(newRecord);
            }

            return;
         default:
            throw new IllegalStateException("Unknown multiple value behavior: " + this.configBean.multipleValuesBehavior);
      }
   }

   private void missingValuesBehaviour(Document query, Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) {
      switch (this.configBean.missingValuesBehavior) {
         case SEND_TO_ERROR:
            if (LOG.isErrorEnabled()) {
               LOG.error(MongoDBErrors.MONGODB_40.getMessage(), query.toJson());
            }

            this.errorRecordHandler.onError(new OnRecordErrorException(record, MongoDBErrors.MONGODB_40, new Object[]{query.toJson()}));
            break;
         case PASS_RECORD_ON:
            batchMaker.addRecord(record);
            break;
         default:
            throw new IllegalStateException("Unknown missing value behavior: " + this.configBean.missingValuesBehavior);
      }

   }

   private void setFieldsInRecord(Record record, Map fields) {
      record.set(this.configBean.resultField, Field.createListMap(new LinkedHashMap(fields)));
   }

   Processor.Context getProcessorContext() {
      return (Processor.Context)this.getContext();
   }

   public void destroy() {
      if (this.atlas != null) {
         this.atlas.destroy();
      }

      super.destroy();
   }
}
