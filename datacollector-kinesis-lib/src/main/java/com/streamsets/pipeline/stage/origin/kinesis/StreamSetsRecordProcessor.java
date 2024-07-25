package com.streamsets.pipeline.stage.origin.kinesis;

import com.amazonaws.services.kinesis.clientlibrary.exceptions.InvalidStateException;
import com.amazonaws.services.kinesis.clientlibrary.exceptions.ShutdownException;
import com.amazonaws.services.kinesis.clientlibrary.exceptions.ThrottlingException;
import com.amazonaws.services.kinesis.clientlibrary.interfaces.IRecordProcessorCheckpointer;
import com.amazonaws.services.kinesis.clientlibrary.interfaces.v2.IRecordProcessor;
import com.amazonaws.services.kinesis.clientlibrary.lib.worker.ShutdownReason;
import com.amazonaws.services.kinesis.clientlibrary.types.InitializationInput;
import com.amazonaws.services.kinesis.clientlibrary.types.ProcessRecordsInput;
import com.amazonaws.services.kinesis.clientlibrary.types.ShutdownInput;
import com.amazonaws.services.kinesis.model.Record;
import com.google.common.base.Throwables;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.lib.kinesis.Errors;
import com.streamsets.pipeline.stage.lib.kinesis.KinesisUtil;
import java.io.IOException;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.BlockingQueue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StreamSetsRecordProcessor implements IRecordProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(StreamSetsRecordProcessor.class);
   private final PushSource.Context context;
   private final DataParserFactory parserFactory;
   private final int maxBatchSize;
   private final BlockingQueue error;
   private final int throttleWaitTime;
   private final int throttleMaxRetries;
   private String shardId;
   private BatchContext batchContext;
   private BatchMaker batchMaker;
   private ErrorRecordHandler errorRecordHandler;

   StreamSetsRecordProcessor(PushSource.Context context, DataParserFactory parserFactory, int maxBatchSize, BlockingQueue error, int throttleWaitTime, int throttleMaxRetries) {
      this.context = context;
      this.parserFactory = parserFactory;
      this.maxBatchSize = maxBatchSize;
      this.error = error;
      this.throttleWaitTime = throttleWaitTime;
      this.throttleMaxRetries = throttleMaxRetries;
   }

   public void initialize(InitializationInput initializationInput) {
      this.shardId = initializationInput.getShardId();
      if (LOG.isDebugEnabled()) {
         LOG.debug("Initializing record processor at: {}", initializationInput.getExtendedSequenceNumber().toString());
         LOG.debug("Initializing record processor for shard: {}", this.shardId);
      }

   }

   private void startBatch() {
      this.batchContext = this.context.startBatch();
      this.batchMaker = this.batchContext.getBatchMaker();
      this.errorRecordHandler = new DefaultErrorRecordHandler(this.context, this.batchContext);
   }

   public void processRecords(ProcessRecordsInput processRecordsInput) {
      LOG.debug("RecordProcessor processRecords called");

      try {
         IRecordProcessorCheckpointer checkpointer = processRecordsInput.getCheckpointer();
         this.startBatch();
         Optional lastProcessedRecord = Optional.empty();
         int recordCount = 0;
         Iterator var5 = processRecordsInput.getRecords().iterator();

         while(var5.hasNext()) {
            Record kRecord = (Record)var5.next();

            try {
               List var10000 = KinesisUtil.processKinesisRecord(this.shardId, kRecord, this.parserFactory);
               BatchMaker var10001 = this.batchMaker;
               Objects.requireNonNull(var10001);
               var10000.forEach((x$0) -> {
                  var10001.addRecord(x$0, new String[0]);
               });
               lastProcessedRecord = Optional.of(kRecord);
               ++recordCount;
               if (recordCount == this.maxBatchSize) {
                  recordCount = 0;
                  this.finishBatch(checkpointer, kRecord);
                  this.startBatch();
                  lastProcessedRecord = Optional.empty();
               }
            } catch (IOException | DataParserException var13) {
               Exception e = var13;
               com.streamsets.pipeline.api.Record record = this.context.createRecord(kRecord.getSequenceNumber());
               record.set(Field.create(kRecord.getData().array()));

               try {
                  this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.KINESIS_03, new Object[]{kRecord.getSequenceNumber(), e.toString(), e}));
                  lastProcessedRecord = Optional.of(kRecord);
               } catch (StageException var12) {
                  StageException ex = var12;
                  lastProcessedRecord.ifPresent((r) -> {
                     this.finishBatch(checkpointer, r);
                  });

                  try {
                     this.error.put(ex);
                  } catch (InterruptedException var11) {
                     Thread.currentThread().interrupt();
                  }

                  return;
               }
            }
         }

         lastProcessedRecord.ifPresent((r) -> {
            this.finishBatch(checkpointer, r);
         });
      } catch (Exception var14) {
         LOG.error("Unknown error while processing records: {}", var14.toString(), var14);
         this.context.reportError(Errors.KINESIS_17, new Object[]{var14.toString()});
      }

   }

   private void finishBatch(IRecordProcessorCheckpointer checkpointer, Record checkpointRecord) {
      try {
         if (!this.context.processBatch(this.batchContext, this.shardId, KinesisUtil.createKinesisRecordId(this.shardId, checkpointRecord))) {
            throw Throwables.propagate(new StageException(Errors.KINESIS_04, new Object[0]));
         }

         try {
            LOG.debug("Checkpointing batch at record: {}", checkpointRecord.toString());
            checkpointer.checkpoint(checkpointRecord);
         } catch (ThrottlingException var4) {
            LOG.debug("Received ThrottlingException when checkpointing at batch {}", checkpointRecord.toString());
            this.context.reportError(Errors.KINESIS_16, new Object[0]);
            this.retryCheckpoint(checkpointer, checkpointRecord);
         }

         if (LOG.isDebugEnabled()) {
            LOG.debug("Checkpointed batch at record {}", checkpointRecord.toString());
         }
      } catch (ShutdownException | InterruptedException | InvalidStateException var5) {
         LOG.error("Error checkpointing batch: {}", var5.toString(), var5);
      }

   }

   private void retryCheckpoint(IRecordProcessorCheckpointer checkpointer, Record checkpointRecord) throws InvalidStateException, ShutdownException, InterruptedException {
      if (this.throttleMaxRetries > 0) {
         LOG.debug("Retry checkpointing batch at record: {}", checkpointRecord.toString());
         int retryCount = 0;

         boolean success;
         for(success = false; retryCount < this.throttleMaxRetries && !success; ++retryCount) {
            Thread.sleep((long)this.throttleWaitTime);

            try {
               checkpointer.checkpoint(checkpointRecord);
               success = true;
            } catch (ThrottlingException var6) {
            }
         }

         if (success) {
            LOG.debug("Successfully checkpointed at record {}, after {} retries.", checkpointRecord.toString(), retryCount);
         } else {
            LOG.debug("Could not checkpoint batch at record {} after {} retries.", checkpointRecord.toString(), retryCount);
         }
      }

   }

   public void shutdown(ShutdownInput shutdownInput) {
      LOG.info("Shutting down record processor for shard: {}", this.shardId);
      if (ShutdownReason.TERMINATE.equals(shutdownInput.getShutdownReason())) {
         try {
            shutdownInput.getCheckpointer().checkpoint();
            LOG.debug("Checkpointed due to record processor shutdown request.");
         } catch (ShutdownException | InvalidStateException var3) {
            LOG.error("Error checkpointing batch: {}", var3.toString(), var3);
         }
      }

   }
}
