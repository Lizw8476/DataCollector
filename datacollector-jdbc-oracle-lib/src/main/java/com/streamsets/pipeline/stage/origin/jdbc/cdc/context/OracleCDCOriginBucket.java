package com.streamsets.pipeline.stage.origin.jdbc.cdc.context;

import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.lmax.disruptor.EventFactory;
import com.lmax.disruptor.EventHandler;
import com.lmax.disruptor.RingBuffer;
import com.lmax.disruptor.WaitStrategy;
import com.lmax.disruptor.dsl.ProducerType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.messaging.OracleCDCOriginDisruptor;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.WorkerType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.threading.DisruptorExceptionHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.threading.OracleCDCOriginBasicExecutor;
import java.text.MessageFormat;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

public class OracleCDCOriginBucket {
   private final OracleCDCOriginRealm realm;
   private final WorkerType workerType;
   private ThreadFactory threadFactory;
   private final EventFactory envelopeFactory;
   private OracleCDCOriginDisruptor disruptor;
   private RingBuffer queue;
   private Map buffer;
   private final EventHandler clearingEventHandler;
   private final EventHandler eventHandler;
   private final Thread.UncaughtExceptionHandler uncaughtExceptionHandler;

   public OracleCDCOriginBucket(OracleCDCOriginRealm realm, WorkerType workerType, EventFactory envelopeFactory, EventHandler clearingEventHandler, EventHandler eventHandler, Thread.UncaughtExceptionHandler uncaughtExceptionHandler) {
      this.realm = realm;
      this.workerType = workerType;
      this.envelopeFactory = envelopeFactory;
      this.clearingEventHandler = clearingEventHandler;
      this.eventHandler = eventHandler;
      this.uncaughtExceptionHandler = uncaughtExceptionHandler;
      this.setup();
   }

   public void setup() {
      this.setupThreadFactory();
      this.setupDisruptor();
      this.setupQueue();
      this.setupBuffer();
   }

   public void teardown() {
      this.teardownDisruptor(false);
   }

   private void setupThreadFactory() {
      this.threadFactory = (new ThreadFactoryBuilder()).setNameFormat(this.setupWorkerThreadName(this.getWorkerType())).setUncaughtExceptionHandler(this.getUncaughtExceptionHandler()).setDaemon(true).build();
   }

   private void setupDisruptor() {
      int ringBufferSize;
      if (this.getWorkerType() == WorkerType.SENDER) {
         ringBufferSize = this.getRealm().getConfiguration().tuning.maxBatchVaultSize;
      } else {
         ringBufferSize = this.getRealm().getConfiguration().tuning.ringBufferSize;
      }

      this.disruptor = new OracleCDCOriginDisruptor(this.envelopeFactory, ringBufferSize, new OracleCDCOriginBasicExecutor(this.getThreadFactory()), ProducerType.SINGLE, (WaitStrategy)this.getRealm().getConfiguration().tuning.ringBufferWaitStrategy.getStrategy().get());
      this.getDisruptor().setDefaultExceptionHandler(new DisruptorExceptionHandler(this.getRealm()));
      this.getDisruptor().handleEventsWith(new EventHandler[]{this.getEventHandler()}).then(new EventHandler[]{this.getClearingEventHandler()});
      this.getDisruptor().start();
   }

   private void setupQueue() {
      this.queue = this.getDisruptor().getRingBuffer();
   }

   private void setupBuffer() {
      this.buffer = new HashMap();
   }

   private void teardownDisruptor(boolean flush) {
      this.getDisruptor().deactivate();

      try {
         if (flush) {
            LogVault.info("(teardown) - Shutting down (flush) Disruptor Bucket");
            this.getDisruptor().shutdown(5000L, TimeUnit.MILLISECONDS);
         } else {
            LogVault.info("(teardown) - Shutting down (no-flush) Disruptor Bucket");
            this.getDisruptor().halt();
         }
      } catch (Throwable var3) {
         LogVault.info("(teardown) - Failed to shutdown Disruptor Bucket", var3);
      }

   }

   private String setupWorkerThreadName(WorkerType workerType) {
      return MessageFormat.format("{0} - <Oracle CDC Origin Worker>::<{1}>::{2}::<%d>", Thread.currentThread().getName(), this.getRealm().getInstance(), workerType.getLabel());
   }

   public OracleCDCOriginRealm getRealm() {
      return this.realm;
   }

   public WorkerType getWorkerType() {
      return this.workerType;
   }

   public ThreadFactory getThreadFactory() {
      return this.threadFactory;
   }

   public EventFactory getEnvelopeFactory() {
      return this.envelopeFactory;
   }

   public OracleCDCOriginDisruptor getDisruptor() {
      return this.disruptor;
   }

   public RingBuffer getQueue() {
      return this.queue;
   }

   public Map getBuffer() {
      return this.buffer;
   }

   public EventHandler getClearingEventHandler() {
      return this.clearingEventHandler;
   }

   public EventHandler getEventHandler() {
      return this.eventHandler;
   }

   public Thread.UncaughtExceptionHandler getUncaughtExceptionHandler() {
      return this.uncaughtExceptionHandler;
   }
}
