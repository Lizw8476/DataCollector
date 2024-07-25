package com.streamsets.pipeline.stage.origin.jdbc.cdc.context;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.WorkerType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.threading.ThreadUncaughtExceptionHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.merger.MergerClearingEventHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.merger.MergerEnvelope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.merger.MergerEventHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.reader.ReaderClearingEventHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.reader.ReaderEnvelope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.reader.ReaderEventHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.sender.SenderClearingEventHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.sender.SenderEnvelope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.sender.SenderEventHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.writer.WriterClearingEventHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.writer.WriterEnvelope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.writer.WriterEventHandler;

public class OracleCDCOriginBucketVault {
   private final OracleCDCOriginRealm realm;
   private OracleCDCOriginBucket readerBucket;
   private OracleCDCOriginBucket mergerBucket;
   private OracleCDCOriginBucket writerBucket;
   private OracleCDCOriginBucket senderBucket;
   private BatchContext batchContext;

   public OracleCDCOriginBucketVault(OracleCDCOriginRealm realm) {
      this.realm = realm;
      this.setup();
   }

   public void setup() {
      this.setupReaderBucket();
      this.setupMergerBucket();
      this.setupWriterBucket();
      this.setupSenderBucket();
   }

   public void teardown() {
      this.teardownReaderBucket();
      this.teardownMergerBucket();
      this.teardownWriterBucket();
      this.teardownSenderBucket();
   }

   private void setupReaderBucket() {
      this.readerBucket = new OracleCDCOriginBucket(this.getRealm(), WorkerType.READER, new ReaderEnvelope(), new ReaderClearingEventHandler(), new ReaderEventHandler(this.getRealm()), new ThreadUncaughtExceptionHandler(this.getRealm()));
   }

   private void setupMergerBucket() {
      this.mergerBucket = new OracleCDCOriginBucket(this.getRealm(), WorkerType.MERGER, new MergerEnvelope(), new MergerClearingEventHandler(), new MergerEventHandler(this.getRealm()), new ThreadUncaughtExceptionHandler(this.getRealm()));
   }

   private void setupWriterBucket() {
      this.writerBucket = new OracleCDCOriginBucket(this.getRealm(), WorkerType.WRITER, new WriterEnvelope(), new WriterClearingEventHandler(), new WriterEventHandler(this.getRealm()), new ThreadUncaughtExceptionHandler(this.getRealm()));
   }

   private void setupSenderBucket() {
      this.senderBucket = new OracleCDCOriginBucket(this.getRealm(), WorkerType.SENDER, new SenderEnvelope(), new SenderClearingEventHandler(), new SenderEventHandler(this.getRealm()), new ThreadUncaughtExceptionHandler(this.getRealm()));
   }

   private void teardownReaderBucket() {
      LogVault.info("Tearing down Reader Bucket");
      this.getReaderBucket().teardown();
   }

   private void teardownMergerBucket() {
      LogVault.info("Tearing down Merger Bucket");
      this.getMergerBucket().teardown();
   }

   private void teardownWriterBucket() {
      LogVault.info("Tearing down Writer Bucket");
      this.getWriterBucket().teardown();
   }

   private void teardownSenderBucket() {
      LogVault.info("Tearing down Sender Bucket");
      this.getSenderBucket().teardown();
   }

   public OracleCDCOriginRealm getRealm() {
      return this.realm;
   }

   public OracleCDCOriginBucket getReaderBucket() {
      return this.readerBucket;
   }

   public OracleCDCOriginBucket getMergerBucket() {
      return this.mergerBucket;
   }

   public OracleCDCOriginBucket getWriterBucket() {
      return this.writerBucket;
   }

   public OracleCDCOriginBucket getSenderBucket() {
      return this.senderBucket;
   }

   private BatchContext getBatchContext() {
      return this.batchContext;
   }

   private OracleCDCOriginBucketVault setBatchContext(BatchContext batchContext) {
      this.batchContext = batchContext;
      return this;
   }
}
