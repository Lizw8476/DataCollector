package com.streamsets.pipeline.stage.origin.mongodb.atlas;

import com.mongodb.MongoClientException;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.event.NoMoreDataEvent;
import com.streamsets.pipeline.lib.mongodb.atlas.config.MongoDBAtlasParameters;
import com.streamsets.pipeline.lib.mongodb.atlas.config.MongoDBErrors;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import org.bson.Document;
import org.bson.json.JsonParseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MongoDBAtlasSource extends MongoDBAtlasAbstractSource {
   private static final Logger LOG = LoggerFactory.getLogger(MongoDBAtlasSource.class);
   protected final MongoDBAtlasSourceConfigBean config;
   private boolean okToSendNoMoreData = true;
   private long recordsSinceLastNoMoreDataEvent = 0L;
   private long errorRecordsSinceLastNoMoreDataEvent = 0L;

   public MongoDBAtlasSource(MongoDBAtlasSourceConfigBean config) {
      super(config, "MongoDBAtlas-Read", config.numberOfRetries, config.retryInterval);
      this.config = config;
   }

   protected List init() {
      List issues = super.init();
      if (issues.isEmpty()) {
         this.setCursorFilters(issues);
         this.setInitialOffsetValue(issues);
      }

      return issues;
   }

   public String produce(String lastBatchOffsetToken, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      this.reachedEndOfNonTailableCursor = false;
      LOG.trace("PRODUCE: {} ", lastBatchOffsetToken);
      this.currentOffsetToken = lastBatchOffsetToken;
      AtomicInteger recordsProduced = new AtomicInteger();
      int sdcBatchSize = this.calculateSdcBatchSize(maxBatchSize);
      this.mongoBatchSize = this.calculateMongoCursorBatchSize(sdcBatchSize);
      this.reportBatchSizeTruncationError(maxBatchSize);
      this.currentOffsetToken = Objects.isNull(this.currentOffsetToken) ? "" : this.currentOffsetToken;
      this.resetBatchWaitExpiration();

      try {
         while(recordsProduced.get() < sdcBatchSize && !this.reachedEndOfNonTailableCursor && !this.timeExpired() && !this.getSourceContext().isStopped()) {
            this.produceRecord(recordsProduced, batchMaker);
         }
      } catch (MongoClientException var7) {
         throw new StageException(MongoDBErrors.MONGODB_12, new Object[]{var7.toString(), var7});
      }

      LOG.trace("PRODUCE ended on {}", this.currentOffsetToken);
      return this.currentOffsetToken;
   }

   void produceRecord(AtomicInteger recordsProduced, BatchMaker batchMaker) {
      Record thisRecord = this.getNextMongoRecord();
      if (Objects.nonNull(thisRecord)) {
         recordsProduced.addAndGet(this.addRecordToBatch(batchMaker, thisRecord));
      } else if (this.iShouldWait) {
         this.sleep();
      } else if (this.reachedEndOfNonTailableCursor) {
         this.cursor.close();
         this.cursor = null;
         this.conditionallyGenerateNoMoreDataEvent();
         if (recordsProduced.get() == 0) {
            this.sleep();
         }
      }

   }

   private int addRecordToBatch(BatchMaker batchMaker, Record rec) {
      this.okToSendNoMoreData = true;
      batchMaker.addRecord(rec, new String[0]);
      ++this.recordsSinceLastNoMoreDataEvent;
      return 1;
   }

   protected void setCursorFilters(List issues) {
      if (this.config.userFilter != null && this.config.userFilter.length() > 0) {
         try {
            this.cursorFilters = Document.parse(this.config.userFilter);
         } catch (JsonParseException var3) {
            LOG.error("Error while connecting to DB", var3);
            issues.add(this.getSourceContext().createConfigIssue(MongoDBAtlasParameters.USER_FILTER.group(), MongoDBAtlasParameters.USER_FILTER.path(), MongoDBErrors.MONGODB_36, new Object[]{this.config.userFilter}));
         }
      }

   }

   private void conditionallyGenerateNoMoreDataEvent() {
      if (this.okToSendNoMoreData) {
         NoMoreDataEvent.EVENT_CREATOR.create(this.getSourceContext()).with("record-count", this.recordsSinceLastNoMoreDataEvent).with("error-count", this.errorRecordsSinceLastNoMoreDataEvent).createAndSend();
         this.recordsSinceLastNoMoreDataEvent = 0L;
         this.errorRecordsSinceLastNoMoreDataEvent = 0L;
         this.okToSendNoMoreData = false;
      }

   }

   Source.Context getSourceContext() {
      return (Source.Context)this.getContext();
   }
}
