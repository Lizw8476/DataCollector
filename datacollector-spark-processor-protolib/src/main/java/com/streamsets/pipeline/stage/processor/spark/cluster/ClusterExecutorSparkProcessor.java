package com.streamsets.pipeline.stage.processor.spark.cluster;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.processor.spark.Errors;
import com.streamsets.pipeline.stage.processor.spark.util.RecordCloner;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Semaphore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ClusterExecutorSparkProcessor extends SingleLaneProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(ClusterExecutorSparkProcessor.class);
   public static final String CLUSTER_ERROR_REASON_HDR = "streamsetsInternalClusterErrorReason";
   private final Semaphore batchReceived = new Semaphore(0);
   private final Semaphore batchTransformed = new Semaphore(0);
   private static final boolean IS_DEBUG_ENABLED;
   private ErrorRecordHandler errorRecordHandler;
   private Iterator batch;
   private SingleLaneProcessor.SingleLaneBatchMaker currentBatchMaker;

   public List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
      return issues;
   }

   public Iterator getBatch() {
      try {
         LOG.debug("Trying to read batch at {}", System.currentTimeMillis());
         this.batchReceived.acquire();
      } catch (InterruptedException var4) {
         LOG.warn("Interrupted while waiting for batch to be received", var4);
         return null;
      }

      LOG.debug("Returning received batch");
      synchronized(this) {
         return this.batch == null ? Collections.emptyIterator() : this.batch;
      }
   }

   public void process(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker singleLaneBatchMaker) throws StageException {
      synchronized(this) {
         this.batch = batch.getRecords();
      }

      this.currentBatchMaker = singleLaneBatchMaker;
      this.batchReceived.release();

      try {
         this.batchTransformed.acquire();
      } catch (InterruptedException var5) {
         LOG.error("Interrupted while waiting for batch to be processed", var5);
         throw new RuntimeException(var5);
      }
   }

   private Iterator clone(Iterator records) {
      List cloned = new ArrayList();
      records.forEachRemaining((record) -> {
         cloned.add(RecordCloner.clone(record, (Processor.Context)this.getContext()));
      });
      return cloned.iterator();
   }

   public void setErrors(Iterator errors) throws StageException {
      errors.forEachRemaining((error) -> {
         try {
            Record cloned = RecordCloner.clone(error, (Processor.Context)this.getContext());
            String reason = cloned.getHeader().getAttribute("streamsetsInternalClusterErrorReason");
            this.errorRecordHandler.onError(new OnRecordErrorException(cloned, Errors.SPARK_04, new Object[]{reason}));
         } catch (Exception var4) {
            throw new RuntimeException(var4);
         }
      });
   }

   public void continueProcessing(Iterator transformed) {
      Iterator var10000 = this.clone(transformed);
      SingleLaneProcessor.SingleLaneBatchMaker var10001 = this.currentBatchMaker;
      Objects.requireNonNull(var10001);
      var10000.forEachRemaining(var10001::addRecord);
      this.currentBatchMaker = null;
      synchronized(this) {
         this.batch = null;
      }

      this.batchTransformed.release();
   }

   static {
      IS_DEBUG_ENABLED = LOG.isDebugEnabled();
   }
}
