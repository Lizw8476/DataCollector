package com.streamsets.pipeline.stage.destination.webclient.definition;

import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.stage.webclient.common.condition.time.WebClientAlarm;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.definition.WebClientBatchOrchestrator;

public class WebClientDestinationBatchOrchestrator implements WebClientBatchOrchestrator {
   private WebClientRealm realm;
   private WebClientAlarm alarm;
   private int recordCount = 0;

   public WebClientAlarm alarm() {
      return this.alarm;
   }

   public synchronized void openBatch() {
      this.recordCount = 0;
      this.alarm.reset();
   }

   public synchronized void writeBatch(Record record) {
      if (record != null) {
         ++this.recordCount;
      }

      if (this.recordCount >= this.getRealm().getMaxBatchSize() || this.alarm.beep()) {
         this.closeBatch();
         this.openBatch();
      }

   }

   public synchronized void closeBatch() {
   }

   public void disposeBatch(boolean force) {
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
      if (batchMaker != null) {
         throw new UnsupportedOperationException();
      }
   }

   public void publishEvent(EventRecord eventRecord) {
      if (this.getRealm().eventsEnabled()) {
         ((Target.Context)this.getRealm().getContext()).toEvent(eventRecord);
      }

   }
}
