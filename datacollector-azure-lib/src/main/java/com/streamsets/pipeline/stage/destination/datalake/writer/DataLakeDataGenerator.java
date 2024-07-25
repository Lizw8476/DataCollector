package com.streamsets.pipeline.stage.destination.datalake.writer;

import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.stage.destination.datalake.IdleClosedException;
import com.streamsets.pipeline.stage.destination.lib.DataGeneratorFormatConfig;
import java.io.IOException;
import java.util.concurrent.Callable;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import org.apache.commons.io.output.CountingOutputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class DataLakeDataGenerator {
   private static final Logger LOG = LoggerFactory.getLogger(DataLakeDataGenerator.class);
   private Future currentIdleCloseFuture = null;
   private volatile boolean idleClosed;
   private final String filePath;
   private final OutputStreamHelper outputStreamHelper;
   private final DataGenerator generator;
   private final CountingOutputStream cos;
   private final ReadWriteLock closeLock = new ReentrantReadWriteLock();
   private final long idleTimeSecs;
   private final AtomicLong recordCount;
   private ScheduledThreadPoolExecutor idleCloseExecutor = new ScheduledThreadPoolExecutor(1, (new ThreadFactoryBuilder()).setNameFormat("Data Lake Idle Close Thread").build());

   DataLakeDataGenerator(String filePath, OutputStreamHelper outputStreamHelper, DataGeneratorFormatConfig dataFormatConfig, long idleTimeSecs) throws IOException, StageException {
      this.filePath = filePath;
      this.outputStreamHelper = outputStreamHelper;
      this.cos = new CountingOutputStream(outputStreamHelper.getOutputStream(filePath));
      this.generator = dataFormatConfig.getDataGeneratorFactory().getGenerator(this.cos, outputStreamHelper.getStreamCloseEventHandler());
      this.idleTimeSecs = idleTimeSecs;
      this.recordCount = new AtomicLong(0L);
      this.idleClosed = false;
   }

   String getFilePath() {
      return this.filePath;
   }

   long getRecordCount() {
      return this.recordCount.get();
   }

   long getByteCount() {
      return this.cos.getByteCount();
   }

   void close() throws IOException, StageException {
      this.close(false);
   }

   void write(Record record) throws IOException, StageException {
      this.closeLock.writeLock().lock();

      try {
         this.generator.write(record);
         this.recordCount.incrementAndGet();
      } finally {
         this.closeLock.writeLock().unlock();
      }

   }

   void flush() throws IOException {
      this.scheduleIdleClose();
      this.throwIfIdleClosed();
      this.closeLock.writeLock().lock();

      try {
         if (this.generator != null) {
            this.generator.flush();
         }
      } finally {
         this.closeLock.writeLock().unlock();
      }

   }

   private void close(boolean idleClosed) throws IOException, StageException {
      this.closeLock.writeLock().lock();
      LOG.debug("Path[{}] - Closing", this.filePath);

      try {
         this.throwIfIdleClosed();
         if (!this.isClosed()) {
            if (this.generator != null) {
               this.generator.close();
            }

            this.idleClosed = idleClosed;
            if (idleClosed && this.outputStreamHelper != null) {
               this.outputStreamHelper.commitFile(this.filePath);
            }

            return;
         }
      } finally {
         this.closeLock.writeLock().unlock();
         if (!idleClosed) {
            this.idleCloseExecutor.shutdownNow();
         }

      }

   }

   private boolean isClosed() {
      this.closeLock.readLock().lock();
      boolean isClosed = this.generator == null;
      this.closeLock.readLock().unlock();
      return isClosed;
   }

   private void scheduleIdleClose() {
      if (this.idleTimeSecs > 0L) {
         this.closeLock.writeLock().lock();

         try {
            if (this.currentIdleCloseFuture != null && !this.currentIdleCloseFuture.isDone()) {
               this.currentIdleCloseFuture.cancel(false);
            }

            if (this.idleCloseExecutor != null && !this.idleCloseExecutor.isShutdown()) {
               this.currentIdleCloseFuture = this.idleCloseExecutor.schedule(new IdleCloseCallable(), this.idleTimeSecs, TimeUnit.SECONDS);
            }
         } catch (Exception var5) {
            LOG.warn(Utils.format("Error while attempting to schedule idle closing for path {}", new Object[]{this.filePath}));
         } finally {
            this.closeLock.writeLock().unlock();
         }
      }

   }

   private void throwIfIdleClosed() throws IdleClosedException {
      if (this.idleClosed) {
         throw new IdleClosedException(Utils.format("{} was closed because the file was idle for {} seconds.", new Object[]{this.filePath, this.idleTimeSecs}));
      }
   }

   private class IdleCloseCallable implements Callable {
      private IdleCloseCallable() {
      }

      public Void call() throws StageException {
         try {
            if (DataLakeDataGenerator.this.generator != null) {
               DataLakeDataGenerator.this.close(true);
            }
         } catch (IOException var2) {
            DataLakeDataGenerator.LOG.error("Error while attempting to close " + DataLakeDataGenerator.this.filePath, var2);
         }

         return null;
      }

      // $FF: synthetic method
      IdleCloseCallable(Object x1) {
         this();
      }
   }
}
