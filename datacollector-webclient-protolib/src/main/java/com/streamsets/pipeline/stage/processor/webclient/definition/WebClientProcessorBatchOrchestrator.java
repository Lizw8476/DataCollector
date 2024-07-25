package com.streamsets.pipeline.stage.processor.webclient.definition;

import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.stage.webclient.common.condition.time.WebClientAlarm;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.definition.WebClientBatchOrchestrator;

public class WebClientProcessorBatchOrchestrator implements WebClientBatchOrchestrator {
   private WebClientRealm realm;
   private SingleLaneProcessor.SingleLaneBatchMaker batchMaker;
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
         this.batchMaker.addRecord(record);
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
      return ((Processor.Context)this.realm.getContext()).cloneRecord(record, postfix);
   }

   public WebClientRealm getRealm() {
      return this.realm;
   }

   public void setRealm(WebClientRealm realm) {
      this.realm = realm;
      this.alarm = new WebClientAlarm(realm);
   }

   public SingleLaneProcessor.SingleLaneBatchMaker getBatchMaker() {
      return this.batchMaker;
   }

   public void setBatchMaker(SingleLaneProcessor.SingleLaneBatchMaker batchMaker) {
      this.batchMaker = batchMaker;
   }

   public void publishEvent(EventRecord eventRecord) {
      if (this.getRealm().eventsEnabled()) {
         ((Processor.Context)this.getRealm().getContext()).toEvent(eventRecord);
      }

   }
}
