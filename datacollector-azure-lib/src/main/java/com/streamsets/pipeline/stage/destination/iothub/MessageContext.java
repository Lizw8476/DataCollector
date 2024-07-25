package com.streamsets.pipeline.stage.destination.iothub;

import com.streamsets.pipeline.api.Record;
import java.util.concurrent.CountDownLatch;

class MessageContext {
   private Record record;
   private CountDownLatch countDownLatch;

   public MessageContext(Record record, CountDownLatch countDownLatch) {
      this.record = record;
      this.countDownLatch = countDownLatch;
   }

   public Record getRecord() {
      return this.record;
   }

   public void setRecord(Record record) {
      this.record = record;
   }

   public CountDownLatch getCountDownLatch() {
      return this.countDownLatch;
   }

   public void setCountDownLatch(CountDownLatch countDownLatch) {
      this.countDownLatch = countDownLatch;
   }
}
