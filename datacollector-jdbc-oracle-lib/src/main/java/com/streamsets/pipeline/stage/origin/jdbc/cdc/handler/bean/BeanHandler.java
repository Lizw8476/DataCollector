package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.bean;

import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.BatchContextWrapper;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.DataHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.bean.miner.BeanBatchContextWrapper;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.DelverTask;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.EventType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.NoticeType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.threading.ThreadUncaughtExceptionHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.delver.DelverEventHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.merger.MergerEnvelope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.merger.MergerEventHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.merger.MergerMessageBean;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.reader.ReaderEnvelope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.reader.ReaderEventHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.reader.ReaderMessageBean;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.sender.SenderEnvelope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.sender.SenderEventHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.sender.SenderMessage;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.writer.WriterEnvelope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.writer.WriterEventHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.writer.WriterMessageBean;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicLong;

public abstract class BeanHandler extends DataHandler {
   private ThreadFactory delverThreadFactory;
   private ExecutorService delverExecutor;

   public BeanHandler(OracleCDCOriginRealm realm) {
      super(realm);
   }

   public void setup() {
      this.setupDelverThreadFactory();
      this.setupDelverExecutor();
   }

   public void prepare() {
   }

   public List init() {
      return new ArrayList();
   }

   public Map offsetParameters() {
      return new HashMap();
   }

   public void teardown() {
      if (this.delverExecutor != null) {
         try {
            this.delverExecutor.shutdownNow();
         } catch (Exception var2) {
         }
      }

   }

   private void setupDelverThreadFactory() {
      this.delverThreadFactory = (new ThreadFactoryBuilder()).setNameFormat(this.setupWorkerThreadName(DelverTask.SAMPLE)).setDaemon(true).setUncaughtExceptionHandler(new ThreadUncaughtExceptionHandler(this.getRealm())).build();
   }

   private String setupWorkerThreadName(DelverTask delverTask) {
      return MessageFormat.format("{0} - <Oracle CDC Origin Delver>::<{1}>::{2}::<%d>", Thread.currentThread().getName(), this.getRealm().getInstance(), delverTask.getLabel());
   }

   private void setupDelverExecutor() {
      this.delverExecutor = Executors.newSingleThreadExecutor(this.getDelverThreadFactory());
   }

   public Future delve(DelverEventHandler eventHandler) {
      AtomicLong start = new AtomicLong(System.currentTimeMillis());
      AtomicLong stop = new AtomicLong();
      this.getDelverExecutor().submit(() -> {
         ReaderMessageBean message;
         for(long record = 0L; record < (long)this.getRealm().getConfiguration().workbench.sampleRecords && eventHandler.getTargetDisruptor().isActive() && this.getRealm().isActive(); ++record) {
            this.getRealm().getMeasures().getDelverRecordsInput().incrementAndGet();
            message = new ReaderMessageBean(this.getRealm().getConfiguration().workbench.beanLoadTechnique, this.getRealm().getConfiguration().workbench.sampleFields, this.getRealm().getConfiguration().workbench.cachedBeanData, this.getRealm().getBeanRepository());
            message.setSignal(this.getSignal().getAndIncrement());
            eventHandler.getTargetQueue().publishEvent(eventHandler, message);
            this.getRealm().getMeasures().getDelverRecordsOutput().incrementAndGet();
            stop.set(System.currentTimeMillis());
            if (stop.get() - start.get() >= (long)this.getRealm().getMaxBatchWaitTime()) {
               start.set(stop.get());
               message = new ReaderMessageBean();
               message.setSignal(this.getSignal().getAndIncrement());
               message.setType(EventType.NOTICE);
               message.setNotice(NoticeType.BATCH_TIMEOUT);
               eventHandler.getTargetQueue().publishEvent(eventHandler, message);
            }
         }

         while(eventHandler.getTargetDisruptor().isActive() && this.getRealm().isActive()) {
            if (this.getRealm().getMaxBatchWaitTime() > -1) {
               if (this.getRealm().getMaxBatchWaitTime() > 0) {
                  try {
                     Thread.sleep((long)this.getRealm().getMaxBatchWaitTime());
                  } catch (InterruptedException var8) {
                     LogVault.error((String)"Bean Handler interrupted", (Throwable)var8);
                     Thread.currentThread().interrupt();
                  }
               }

               message = new ReaderMessageBean();
               message.setSignal(this.getSignal().getAndIncrement());
               message.setType(EventType.NOTICE);
               message.setNotice(NoticeType.BATCH_TIMEOUT);
               eventHandler.getTargetQueue().publishEvent(eventHandler, message);
            } else {
               try {
                  Thread.sleep(5000L);
               } catch (InterruptedException var7) {
                  LogVault.error((String)"Bean Handler interrupted", (Throwable)var7);
                  Thread.currentThread().interrupt();
               }
            }
         }

      });
      return null;
   }

   public Future interpret() {
      return null;
   }

   public void read(ReaderEnvelope envelope, long sequence, boolean endOfBatch, ReaderEventHandler eventHandler) {
      this.getRealm().getMeasures().getReaderRecordsInput().incrementAndGet();
      if (eventHandler.getSourceDisruptor().isActive() && eventHandler.getTargetDisruptor().isActive() && this.getRealm().isActive()) {
         MergerMessageBean message = new MergerMessageBean();
         message.setSignal(this.getSignal().getAndIncrement());
         message.setData(((ReaderMessageBean)envelope.getMessage()).getData());
         message.setType(((ReaderMessageBean)envelope.getMessage()).getType());
         message.setNotice(((ReaderMessageBean)envelope.getMessage()).getNotice());
         eventHandler.getTargetQueue().publishEvent(eventHandler, message);
         this.getRealm().getMeasures().getReaderRecordsOutput().incrementAndGet();
      }

   }

   public void merge(MergerEnvelope envelope, long sequence, boolean endOfBatch, MergerEventHandler eventHandler) {
      this.getRealm().getMeasures().getMergerRecordsInput().incrementAndGet();
      if (eventHandler.getSourceDisruptor().isActive() && eventHandler.getTargetDisruptor().isActive() && this.getRealm().isActive()) {
         WriterMessageBean message = new WriterMessageBean();
         message.setSignal(this.getSignal().getAndIncrement());
         message.setData(((MergerMessageBean)envelope.getMessage()).getData());
         message.setType(((MergerMessageBean)envelope.getMessage()).getType());
         message.setNotice(((MergerMessageBean)envelope.getMessage()).getNotice());
         eventHandler.getTargetQueue().publishEvent(eventHandler, message);
         this.getRealm().getMeasures().getMergerRecordsOutput().incrementAndGet();
      }

   }

   public void write(WriterEnvelope envelope, long sequence, boolean endOfBatch, WriterEventHandler eventHandler) {
      this.getRealm().getMeasures().getWriterRecordsInput().incrementAndGet();
      if (eventHandler.getSourceDisruptor().isActive() && eventHandler.getTargetDisruptor().isActive() && this.getRealm().isActive()) {
         if (this.getBatchContextWrapper() == null) {
            this.setBatchContextWrapper(new BeanBatchContextWrapper(this.getRealm()));
            this.getRealm().getMeasures().getWriterBatchesBuffer().incrementAndGet();
         }

         if (((WriterMessageBean)envelope.getMessage()).getType().equals(EventType.NOTICE) && ((WriterMessageBean)envelope.getMessage()).getNotice().equals(NoticeType.BATCH_TIMEOUT)) {
            if (this.getBatchContextWrapper() != null) {
               SenderMessage message = new SenderMessage();
               message.setSignal(this.getSignal().incrementAndGet());
               message.setBatchContext(this.getBatchContextWrapper().stop());
               message.setBatchSize(this.getBatchSize().get());
               eventHandler.getTargetQueue().publishEvent(eventHandler, message);
               this.getRealm().getMeasures().getWriterRecordsOutput().addAndGet(this.getBatchSize().get());
               this.getRealm().getMeasures().getWriterBatchesOutput().incrementAndGet();
               this.setBatchContextWrapper(null);
               this.getRecordCount().set(0L);
               this.getBatchSize().set(0L);
            }
         } else {
            this.getRecordCount().incrementAndGet();
            Record record = this.getRealm().getContext().createRecord(Long.toString(this.getRecordId().incrementAndGet()));
            Map fields = new HashMap();
            ((WriterMessageBean)envelope.getMessage()).getData().forEach((key, value) -> {
               fields.put(key, Field.create(value));
            });
            record.set(Field.create(fields));
            this.getBatchContextWrapper().addRecord(record);
            this.getRealm().getMeasures().getWriterRecordsBuffer().incrementAndGet();
            this.getBatchSize().incrementAndGet();
            if (this.getRecordCount().get() == (long)this.getRealm().getMaxBatchSize()) {
               SenderMessage message = new SenderMessage();
               message.setSignal(this.getSignal().incrementAndGet());
               message.setBatchContext(this.getBatchContextWrapper().stop());
               message.setBatchSize(this.getBatchSize().get());
               eventHandler.getTargetQueue().publishEvent(eventHandler, message);
               this.getRealm().getMeasures().getWriterRecordsOutput().addAndGet(this.getBatchSize().get());
               this.getRealm().getMeasures().getWriterBatchesOutput().incrementAndGet();
               this.setBatchContextWrapper(null);
               this.getRecordCount().set(0L);
               this.getBatchSize().set(0L);
            }
         }
      }

   }

   public void send(SenderEnvelope envelope, long sequence, boolean endOfBatch, SenderEventHandler eventHandler) {
      this.getRealm().getMeasures().getSenderRecordsInput().addAndGet(((SenderMessage)envelope.getMessage()).getBatchSize().get());
      this.getRealm().getMeasures().getSenderBatchesInput().incrementAndGet();
      if (eventHandler.getSourceDisruptor().isActive() && this.getRealm().isActive()) {
         if (!this.getRealm().getContext().processBatch(((SenderMessage)envelope.getMessage()).getBatchContext(), "offset", this.getRealm().getOffsetManager().getCurrentOffsetString())) {
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1157, new Object[0]);
         }

         this.getRealm().getMeasures().getSenderRecordsOutput().addAndGet(((SenderMessage)envelope.getMessage()).getBatchSize().get());
         this.getRealm().getMeasures().getSenderBatchesOutput().incrementAndGet();
      } else {
         LogVault.info("Discarding batch as pipeline is stopping");
      }

   }

   public void buildReaderMessage(ReaderEnvelope envelope, long sequence, ReaderMessageBean message) {
      envelope.setMessage(message);
   }

   public void buildMergerMessage(MergerEnvelope envelope, long sequence, MergerMessageBean message) {
      envelope.setMessage(message);
   }

   public void buildWriterMessage(WriterEnvelope envelope, long sequence, WriterMessageBean message) {
      envelope.setMessage(message);
   }

   public void buildSenderMessage(SenderEnvelope envelope, long sequence, SenderMessage message) {
      envelope.setMessage(message);
   }

   public ThreadFactory getDelverThreadFactory() {
      return this.delverThreadFactory;
   }

   public ExecutorService getDelverExecutor() {
      return this.delverExecutor;
   }
}
