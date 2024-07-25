package com.streamsets.pipeline.stage.origin.mongodb;

import com.mongodb.CursorType;
import com.mongodb.MongoClientException;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.event.NoMoreDataEvent;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import com.streamsets.pipeline.stage.common.mongodb.Errors;
import com.streamsets.pipeline.stage.common.mongodb.Groups;
import com.streamsets.pipeline.stage.common.mongodb.MongoDBUtil;
import java.io.IOException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MongoDBSource extends AbstractMongoDBSource {
   private static final Logger LOG = LoggerFactory.getLogger(MongoDBSource.class);
   private static final String TIMESTAMP_FORMAT = "yyyy-MM-dd HH:mm:ss";
   private ObjectId initialObjectId;
   private String initialId;
   private Date initialDate;
   private long recordsSinceLastNMREvent = 0L;
   private long errorRecordsSinceLastNMREvent = 0L;
   private final SimpleDateFormat dateFormatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
   private boolean checkBatchSize = true;

   public MongoDBSource(MongoSourceConfigBean configBean) {
      super(configBean);
   }

   protected List init() {
      List issues = super.init();
      if (this.configBean.offsetType == OffsetFieldType.STRING) {
         this.initialId = this.configBean.initialOffset;
      } else {
         if (this.configBean.initialOffset == null || this.configBean.initialOffset.isEmpty()) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.MONGODB.name(), "configBean.initialOffset", Errors.MONGODB_19, new Object[]{this.configBean.initialOffset}));
            return issues;
         }

         try {
            this.initialObjectId = new ObjectId((new SimpleDateFormat("yyyy-MM-dd HH:mm:ss")).parse(this.configBean.initialOffset));
            this.initialDate = this.dateFormatter.parse(this.configBean.initialOffset);
         } catch (ParseException var3) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.MONGODB.name(), "configBean.initialOffset", Errors.MONGODB_05, new Object[]{this.configBean.initialOffset, this.configBean.offsetType.getLabel()}));
         }
      }

      return issues;
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      lastSourceOffset = lastSourceOffset == null ? "" : lastSourceOffset;
      String nextSourceOffset = lastSourceOffset;
      int numRecords = 0;
      this.prepareCursor(maxBatchSize, this.configBean.offsetField, lastSourceOffset);
      long batchWaitTime = System.currentTimeMillis() + this.configBean.maxBatchWaitTime * 1000L;

      try {
         int batchSize = Math.min(this.configBean.batchSize, maxBatchSize);
         if (!((Source.Context)this.getContext()).isPreview() && this.checkBatchSize && this.configBean.batchSize > maxBatchSize) {
            ((Source.Context)this.getContext()).reportError(Errors.MONGODB_43, new Object[]{maxBatchSize});
            this.checkBatchSize = false;
         }

         while(numRecords < batchSize && System.currentTimeMillis() < batchWaitTime) {
            LOG.trace("Trying to get next doc from cursor");
            Document doc = (Document)this.cursor.tryNext();
            if (null == doc) {
               LOG.trace("Doc was null");
               if (!this.configBean.isCapped) {
                  LOG.trace("Collection is not capped.");
                  LOG.trace("Closing cursor.");
                  this.cursor.close();
                  this.cursor = null;
                  long waitTime = Math.max(0L, batchWaitTime - System.currentTimeMillis());
                  LOG.trace("Sleeping for: {}", waitTime);
                  ThreadUtil.sleep(waitTime);
                  this.conditionallyGenerateNoMoreDataEvent();
                  return nextSourceOffset;
               }
            } else {
               Object offsetFieldObject;
               if (this.configBean.offsetField.indexOf(46) == -1) {
                  offsetFieldObject = doc.get(this.configBean.offsetField);
               } else {
                  offsetFieldObject = this.getNestedFieldObject(doc);
               }

               if (offsetFieldObject == null || this.configBean.offsetType == OffsetFieldType.OBJECTID && !(offsetFieldObject instanceof ObjectId) || this.configBean.offsetType == OffsetFieldType.STRING && !(offsetFieldObject instanceof String) || this.configBean.offsetType == OffsetFieldType.DATE && !(offsetFieldObject instanceof Date)) {
                  LOG.debug(Errors.MONGODB_05.getMessage(), doc.toString(), this.configBean.offsetType.getLabel());
                  this.errorRecordHandler.onError(Errors.MONGODB_05, new Object[]{doc, this.configBean.offsetType.getLabel()});
                  ++this.errorRecordsSinceLastNMREvent;
               } else {
                  Map fields;
                  try {
                     fields = MongoDBUtil.createFieldFromDocument(doc);
                  } catch (IOException var14) {
                     LOG.debug(Utils.format(Errors.MONGODB_10.name(), new Object[]{var14.toString()}), var14);
                     this.errorRecordHandler.onError(Errors.MONGODB_10, new Object[]{var14.toString(), var14});
                     ++this.errorRecordsSinceLastNMREvent;
                     continue;
                  }

                  nextSourceOffset = this.getNextSourceOffset(doc);
                  String recordContext = MongoDBUtil.getSourceRecordId(this.configBean.mongoConfig.connection.connectionString, this.configBean.mongoConfig.database, this.configBean.mongoConfig.collection, nextSourceOffset);
                  Record record = ((Source.Context)this.getContext()).createRecord(recordContext);
                  record.set(Field.create(fields));
                  batchMaker.addRecord(record, new String[0]);
                  ++numRecords;
                  ++this.recordsSinceLastNMREvent;
               }
            }
         }

         return nextSourceOffset;
      } catch (MongoClientException var15) {
         throw new StageException(Errors.MONGODB_12, new Object[]{var15.toString(), var15});
      }
   }

   private Object getNestedFieldObject(Document doc) throws StageException {
      String[] keys = this.configBean.offsetField.split("\\.");
      return this.getNestedFieldObject(doc, keys, 0);
   }

   private Object getNestedFieldObject(Document doc, String[] keys, int i) throws StageException {
      if (keys.length - 1 == i) {
         return doc.get(keys[i]);
      } else {
         if (!doc.containsKey(keys[i])) {
            this.errorRecordHandler.onError(Errors.MONGODB_11, new Object[]{this.configBean.offsetField, doc.toString()});
            ++this.errorRecordsSinceLastNMREvent;
         }

         return this.getNestedFieldObject((Document)doc.get(keys[i]), keys, i + 1);
      }
   }

   private String getNextSourceOffset(Document doc) throws StageException {
      String[] keys = this.configBean.offsetField.split("\\.");
      return this.parseSourceOffset(doc, keys, 0);
   }

   private String parseSourceOffset(Document doc, String[] keys, int i) throws StageException {
      if (keys.length - 1 == i) {
         if (this.configBean.offsetType == OffsetFieldType.STRING) {
            return doc.get(keys[i]).toString();
         } else if (this.configBean.offsetType == OffsetFieldType.OBJECTID) {
            return doc.getObjectId(keys[i]).toHexString();
         } else if (this.configBean.offsetType == OffsetFieldType.DATE) {
            return this.dateFormatter.format(doc.getDate(keys[i]));
         } else {
            throw new StageException(Errors.MONGODB_20, new Object[]{this.configBean.offsetType});
         }
      } else {
         if (!doc.containsKey(keys[i])) {
            this.errorRecordHandler.onError(Errors.MONGODB_11, new Object[]{this.configBean.offsetField, doc.toString()});
            ++this.errorRecordsSinceLastNMREvent;
         }

         return this.parseSourceOffset((Document)doc.get(keys[i]), keys, i + 1);
      }
   }

   private void prepareCursor(int maxBatchSize, String offsetField, String lastSourceOffset) throws StageException {
      String stringOffset = "";
      ObjectId objectIdOffset = null;
      Date dateOffset = null;
      if (null == this.cursor) {
         if (null != lastSourceOffset && !lastSourceOffset.isEmpty()) {
            if (this.configBean.offsetType == OffsetFieldType.STRING) {
               stringOffset = lastSourceOffset;
            } else if (this.configBean.offsetType == OffsetFieldType.OBJECTID) {
               objectIdOffset = new ObjectId(lastSourceOffset);
            } else if (this.configBean.offsetType == OffsetFieldType.DATE) {
               try {
                  dateOffset = this.dateFormatter.parse(lastSourceOffset);
               } catch (ParseException var8) {
                  throw new StageException(Errors.MONGODB_21, new Object[]{lastSourceOffset});
               }
            }
         } else {
            objectIdOffset = this.initialObjectId;
            stringOffset = this.initialId;
            dateOffset = this.initialDate;
         }

         LOG.debug("Getting new cursor with params: {} {} {}", new Object[]{maxBatchSize, offsetField, this.configBean.offsetType == OffsetFieldType.STRING ? stringOffset : (this.configBean.offsetType == OffsetFieldType.OBJECTID ? objectIdOffset : dateOffset)});
         if (this.configBean.isCapped) {
            this.cursor = this.mongoCollection.find(Filters.gt(offsetField, this.configBean.offsetType == OffsetFieldType.STRING ? stringOffset : (this.configBean.offsetType == OffsetFieldType.OBJECTID ? objectIdOffset : dateOffset))).cursorType(CursorType.TailableAwait).batchSize(maxBatchSize).iterator();
         } else {
            this.cursor = this.mongoCollection.find(Filters.gt(offsetField, this.configBean.offsetType == OffsetFieldType.STRING ? stringOffset : (this.configBean.offsetType == OffsetFieldType.OBJECTID ? objectIdOffset : dateOffset))).sort(Sorts.ascending(new String[]{offsetField})).cursorType(CursorType.NonTailable).batchSize(maxBatchSize).iterator();
         }
      }

   }

   private void conditionallyGenerateNoMoreDataEvent() {
      if (this.recordsSinceLastNMREvent != 0L || this.errorRecordsSinceLastNMREvent != 0L) {
         NoMoreDataEvent.EVENT_CREATOR.create((Source.Context)this.getContext()).with("record-count", this.recordsSinceLastNMREvent).with("error-count", this.errorRecordsSinceLastNMREvent).createAndSend();
         this.recordsSinceLastNMREvent = 0L;
         this.errorRecordsSinceLastNMREvent = 0L;
      }

   }
}
