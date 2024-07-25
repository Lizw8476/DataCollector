package com.streamsets.pipeline.stage.origin.webclient.definition;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.common.condition.time.WebClientAlarm;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.definition.WebClientBatchOrchestrator;

public class WebClientOriginBatchOrchestrator implements WebClientBatchOrchestrator {
   private WebClientRealm realm;
   private BatchContext batchContext;
   private WebClientAlarm alarm;
   private int recordCount = 0;

   public WebClientAlarm alarm() {
      return this.alarm;
   }

   public synchronized void openBatch() {
      this.batchContext = ((PushSource.Context)this.getRealm().getContext()).startBatch();
      this.recordCount = 0;
      this.alarm.reset();
   }

   public synchronized void writeBatch(Record record) {
      if (record != null) {
         this.batchContext.getBatchMaker().addRecord(record, new String[0]);
         ++this.recordCount;
      }

      if (this.recordCount >= this.getRealm().getMaxBatchSize() || this.alarm.beep()) {
         this.closeBatch();
         this.openBatch();
      }

   }

   public synchronized void closeBatch() {
      if (this.batchContext != null) {
         ((PushSource.Context)this.getRealm().getContext()).processBatch(this.batchContext, "offset", this.getRealm().getOffsetManager().getCurrentOffsetString());
      }

   }

   public synchronized void disposeBatch(boolean force) {
      if (force || !this.alarm.forever() || this.alarm.forever() && (this.recordCount >= this.getRealm().getMaxBatchSize() || this.recordCount == 0)) {
         this.closeBatch();
         this.openBatch();
      }

   }

   public synchronized int recordCount() {
      return this.recordCount;
   }

   public Record cloneRecord(Record record, String postfix) {
      throw new UnsupportedOperationException();
   }

   public WebClientRealm getRealm() {
      return this.realm;
   }

   public void setRealm(WebClientRealm realm) {
      this.realm = realm;
      this.alarm = new WebClientAlarm(realm);
   }

   public SingleLaneProcessor.SingleLaneBatchMaker getBatchMaker() {
      throw new UnsupportedOperationException();
   }

   public void setBatchMaker(SingleLaneProcessor.SingleLaneBatchMaker batchMaker) {
      throw new UnsupportedOperationException();
   }

   public void publishEvent(EventRecord eventRecord) {
      if (this.getRealm().eventsEnabled()) {
         BatchContext batchContext = ((PushSource.Context)this.getRealm().getContext()).startBatch();
         batchContext.toEvent(eventRecord);
         if (!((PushSource.Context)this.getRealm().getContext()).processBatch(batchContext)) {
            throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0029, new Object[]{eventRecord});
         }
      }

   }
}
