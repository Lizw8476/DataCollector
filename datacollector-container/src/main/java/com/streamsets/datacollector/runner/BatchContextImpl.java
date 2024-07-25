package com.streamsets.datacollector.runner;

import com.google.common.base.Preconditions;
import com.streamsets.datacollector.record.EventRecordImpl;
import com.streamsets.datacollector.record.RecordImpl;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.ErrorMessage;
import java.util.Collection;
import java.util.List;

public class BatchContextImpl implements BatchContext {
   private FullPipeBatch pipeBatch;
   private BatchMaker batchMaker;
   private long startTime;
   private long startProcessingTime;
   private String originStageName;
   private String originStageLabel;
   private boolean processed;
   private final RecordCloner recordCloner;
   private final BatchTimeCorrector batchTimeCorrector;

   public BatchContextImpl(FullPipeBatch pipeBatch, boolean recordByRef, BatchTimeCorrector batchTimeCorrector) {
      this.pipeBatch = pipeBatch;
      this.processed = false;
      this.startTime = System.currentTimeMillis();
      this.recordCloner = new RecordCloner(recordByRef);
      this.batchTimeCorrector = batchTimeCorrector;
   }

   public BatchTimeCorrector getBatchTimeCorrector() {
      return this.batchTimeCorrector;
   }

   public void adjustBatchTime(long timeAdjustment) {
      this.batchTimeCorrector.adjustBatchTime(timeAdjustment);
   }

   public void toError(Record record, Exception ex) {
      Preconditions.checkNotNull(record, "record cannot be null");
      Preconditions.checkNotNull(ex, "exception cannot be null");
      if (ex instanceof StageException) {
         this.toError(record, new ErrorMessage((StageException)ex));
      } else {
         this.toError(record, new ErrorMessage(ContainerError.CONTAINER_0001, new Object[]{ex.toString(), ex}));
      }

   }

   public void toError(Record record, String errorMessage) {
      Preconditions.checkNotNull(record, "record cannot be null");
      Preconditions.checkNotNull(errorMessage, "errorMessage cannot be null");
      this.toError(record, new ErrorMessage(ContainerError.CONTAINER_0001, new Object[]{errorMessage}));
   }

   public void toError(Record record, ErrorCode errorCode, Object... args) {
      Preconditions.checkNotNull(record, "record cannot be null");
      Preconditions.checkNotNull(errorCode, "errorId cannot be null");
      this.toError(record, new ErrorMessage(errorCode, args));
   }

   private void toError(Record record, ErrorMessage errorMessage) {
      RecordImpl recordImpl = this.recordCloner.cloneRecordIfNeeded(record);
      if (recordImpl.isInitialRecord()) {
         recordImpl.getHeader().setSourceRecord(recordImpl);
         recordImpl.setInitialRecord(false);
      }

      recordImpl.getHeader().setError(this.originStageName, this.originStageLabel, errorMessage);
      this.pipeBatch.getErrorSink().addRecord(this.originStageName, recordImpl);
   }

   public void toEvent(EventRecord record) {
      EventRecordImpl recordImpl = this.recordCloner.cloneEventIfNeeded(record);
      if (recordImpl.isInitialRecord()) {
         recordImpl.getHeader().setSourceRecord(recordImpl);
         recordImpl.setInitialRecord(false);
      }

      this.pipeBatch.getEventSink().addEvent(this.originStageName, recordImpl);
   }

   public void complete(Record record) {
      this.pipeBatch.getProcessedSink().addRecord(this.originStageName, record);
   }

   public void complete(Collection records) {
      this.pipeBatch.getProcessedSink().addRecords(this.originStageName, records);
   }

   public BatchMaker getBatchMaker() {
      return this.batchMaker;
   }

   public void setBatchMaker(BatchMaker batchMaker) {
      this.batchMaker = batchMaker;
   }

   public void setOriginStageName(String originStage, String originStageLabel) {
      this.originStageName = originStage;
      this.originStageLabel = originStageLabel;
   }

   public FullPipeBatch getPipeBatch() {
      return this.pipeBatch;
   }

   public long getStartTime() {
      return this.startTime;
   }

   public List getSourceResponseRecords() {
      return this.pipeBatch.getSourceResponseSink().getResponseRecords();
   }

   public void setProcessed(boolean processed) {
      this.processed = processed;
   }

   public void ensureState() {
      Preconditions.checkState(!this.processed, "Batch was already processed and can't be processed again.");
   }
}
