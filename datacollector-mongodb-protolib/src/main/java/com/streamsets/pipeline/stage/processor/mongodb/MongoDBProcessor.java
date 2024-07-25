package com.streamsets.pipeline.stage.processor.mongodb;

import com.google.common.base.Throwables;
import com.google.common.cache.LoadingCache;
import com.mongodb.WriteConcern;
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
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.common.mongodb.Errors;
import com.streamsets.pipeline.stage.common.mongodb.Groups;
import com.streamsets.pipeline.stage.common.mongodb.MongoDBManager;
import com.streamsets.pipeline.stage.processor.kv.LookupUtils;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import org.apache.commons.io.IOUtils;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MongoDBProcessor extends SingleLaneRecordProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(MongoDBProcessor.class);
   private final MongoDBProcessorConfigBean configBean;
   private ErrorRecordHandler errorRecordHandler;
   private MongoDBManager mongoDBManager;
   private MongoCollection mongoCollection;
   private LoadingCache cache;
   private CacheCleaner cacheCleaner;

   protected MongoDBProcessor(MongoDBProcessorConfigBean config) {
      this.configBean = config;
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
      this.mongoDBManager = this.configBean.mongoConfig.getMongoDB(this.getContext(), issues, this.configBean.readPreference.getReadPreference(), null);
      if (!issues.isEmpty()) {
         return issues;
      } else {
         this.mongoCollection = this.mongoDBManager.createCollection(this.getContext(), issues, this.configBean.readPreference.getReadPreference(), null, this.configBean.mongoConfig.database, this.configBean.mongoConfig.collection);
         if (!issues.isEmpty()) {
            return issues;
         } else {
            if (this.configBean.fieldMapping.isEmpty()) {
               issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.MONGODB.name(), "configBean.fieldMapping", Errors.MONGODB_41, new Object[]{Errors.MONGODB_41.getMessage()}));
            }

            if (!issues.isEmpty()) {
               return issues;
            } else {
               MongoDBLookupLoader lookupLoader = new MongoDBLookupLoader(this.mongoCollection);
               this.cache = LookupUtils.buildCache(lookupLoader, this.configBean.cacheConfig);
               this.cacheCleaner = new CacheCleaner(this.cache, "MongoDBProcessor", 600000L);
               return issues;
            }
         }
      }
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
         MongoDBFieldColumnMapping mapping = (MongoDBFieldColumnMapping)var4.next();
         if (record.has(mapping.sdcField) && record.get(mapping.sdcField) != null) {
            query.append(mapping.keyName, record.get(mapping.sdcField).getValue());
         }
      }

      if (query.isEmpty()) {
         throw new OnRecordErrorException(Errors.MONGODB_42, new Object[]{record});
      } else {
         Optional entry;
         try {
            entry = (Optional)this.cache.get(query);
         } catch (ExecutionException var10) {
            Throwables.propagateIfPossible(var10.getCause(), StageException.class);
            throw new IllegalStateException(var10);
         }

         if (entry.isPresent()) {
            List values = (List)entry.get();
            switch (this.configBean.multipleValuesBehavior) {
               case FIRST_ONLY:
                  this.setFieldsInRecord(record, (Map)values.get(0));
                  batchMaker.addRecord(record);
                  break;
               case SPLIT_INTO_MULTIPLE_RECORDS:
                  int i = 0;
                  Iterator var7 = values.iterator();

                  while(var7.hasNext()) {
                     Map lookupItem = (Map)var7.next();
                     Record newRecord = ((Processor.Context)this.getContext()).cloneRecord(record, String.valueOf(i++));
                     this.setFieldsInRecord(newRecord, lookupItem);
                     batchMaker.addRecord(newRecord);
                  }

                  return;
               default:
                  throw new IllegalStateException("Unknown multiple value behavior: " + this.configBean.multipleValuesBehavior);
            }
         } else {
            switch (this.configBean.missingValuesBehavior) {
               case SEND_TO_ERROR:
                  LOG.error(Errors.MONGODB_40.getMessage(), query.toJson());
                  this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.MONGODB_40, new Object[]{query.toJson()}));
                  break;
               case PASS_RECORD_ON:
                  batchMaker.addRecord(record);
                  break;
               default:
                  throw new IllegalStateException("Unknown missing value behavior: " + this.configBean.missingValuesBehavior);
            }
         }

      }
   }

   private void setFieldsInRecord(Record record, Map fields) {
      record.set(this.configBean.resultField, Field.createListMap(new LinkedHashMap(fields)));
   }

   public void destroy() {
      IOUtils.closeQuietly(this.mongoDBManager);
      super.destroy();
   }
}
