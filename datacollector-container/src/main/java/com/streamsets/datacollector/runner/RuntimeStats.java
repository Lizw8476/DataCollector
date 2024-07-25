package com.streamsets.datacollector.runner;

import com.fasterxml.jackson.core.JsonGenerator;
import com.streamsets.datacollector.http.GaugeValue;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

public class RuntimeStats implements GaugeValue {
   private final AtomicLong batchCount = new AtomicLong(0L);
   private final AtomicLong idleBatchCount = new AtomicLong(0L);
   private long timeOfLastReceivedRecord = System.currentTimeMillis();
   private long lastBatchInputRecordsCount;
   private long lastBatchOutputRecordsCount;
   private long lastBatchErrorRecordsCount;
   private long lastBatchErrorMessagesCount;
   private long totalRunners;
   private long availableRunners;
   private final Set currentStages = new HashSet();

   public long getBatchCount() {
      return this.batchCount.get();
   }

   public long getIdleBatchCount() {
      return this.idleBatchCount.get();
   }

   public void incBatchCount() {
      this.batchCount.incrementAndGet();
   }

   public void incIdleBatchCount() {
      this.idleBatchCount.incrementAndGet();
   }

   public long getTimeOfLastReceivedRecord() {
      return this.timeOfLastReceivedRecord;
   }

   public void setTimeOfLastReceivedRecord(long timeOfLastReceivedRecord) {
      this.timeOfLastReceivedRecord = timeOfLastReceivedRecord;
   }

   public long getLastBatchInputRecordsCount() {
      return this.lastBatchInputRecordsCount;
   }

   public void setLastBatchInputRecordsCount(long lastBatchInputRecordsCount) {
      this.lastBatchInputRecordsCount = lastBatchInputRecordsCount;
   }

   public long getLastBatchErrorRecordsCount() {
      return this.lastBatchErrorRecordsCount;
   }

   public void setLastBatchErrorRecordsCount(long lastBatchErrorRecordsCount) {
      this.lastBatchErrorRecordsCount = lastBatchErrorRecordsCount;
   }

   public long getLastBatchOutputRecordsCount() {
      return this.lastBatchOutputRecordsCount;
   }

   public void setLastBatchOutputRecordsCount(long lastBatchOutputRecordsCount) {
      this.lastBatchOutputRecordsCount = lastBatchOutputRecordsCount;
   }

   public long getLastBatchErrorMessagesCount() {
      return this.lastBatchErrorMessagesCount;
   }

   public void setLastBatchErrorMessagesCount(long lastBatchErrorMessagesCount) {
      this.lastBatchErrorMessagesCount = lastBatchErrorMessagesCount;
   }

   public long getTotalRunners() {
      return this.totalRunners;
   }

   public void setTotalRunners(long totalRunners) {
      this.totalRunners = totalRunners;
   }

   public long getAvailableRunners() {
      return this.availableRunners;
   }

   public void setAvailableRunners(long availableRunners) {
      this.availableRunners = availableRunners;
   }

   public synchronized Set getCurrentStages() {
      return new HashSet(this.currentStages);
   }

   public synchronized void addToCurrentStages(String currentStage) {
      this.currentStages.add(currentStage);
   }

   public synchronized void clearCurrentStages() {
      this.currentStages.clear();
   }

   public synchronized void removeFromCurrentStages(String stage) {
      this.currentStages.remove(stage);
   }

   public void serialize(JsonGenerator jg) throws IOException {
      jg.writeStartObject();
      jg.writeObjectField("batchCount", this.batchCount.get());
      jg.writeObjectField("idleBatchCount", this.idleBatchCount.get());
      jg.writeObjectField("timeOfLastReceivedRecord", this.timeOfLastReceivedRecord);
      jg.writeObjectField("lastBatchInputRecordsCount", this.lastBatchInputRecordsCount);
      jg.writeObjectField("lastBatchOutputRecordsCount", this.lastBatchOutputRecordsCount);
      jg.writeObjectField("lastBatchErrorRecordsCount", this.lastBatchErrorRecordsCount);
      jg.writeObjectField("lastBatchErrorMessagesCount", this.lastBatchErrorMessagesCount);
      jg.writeObjectField("totalRunners", this.totalRunners);
      jg.writeObjectField("availableRunners", this.availableRunners);
      jg.writeEndObject();
   }
}
