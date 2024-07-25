package com.streamsets.pipeline.stage.destination.hdfs.writer;

import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.lib.generator.StreamCloseEventHandler;
import com.streamsets.pipeline.stage.destination.hdfs.IdleClosedException;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Callable;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import org.apache.commons.io.output.CountingOutputStream;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.SequenceFile;
import org.apache.hadoop.io.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RecordWriter {
   private static final Logger LOG = LoggerFactory.getLogger(RecordWriter.class);
   private static final boolean IS_TRACE_ENABLED;
   private volatile long expires;
   private long idleTimeout;
   private final Path path;
   private final DataGeneratorFactory generatorFactory;
   private long recordCount;
   private CountingOutputStream textOutputStream;
   private DataGenerator generator;
   private boolean textFile;
   private SequenceFile.Writer seqWriter;
   private String keyEL;
   private ELEval keyElEval;
   private ELVars elVars;
   private Text key;
   private Text value;
   private boolean seqFile;
   private boolean idleClosed;
   private Future currentIdleCloseFuture;
   private ActiveRecordWriters writers;
   private boolean batchContainsData;
   private volatile boolean renamed;
   private final ReadWriteLock closeLock;
   private ScheduledThreadPoolExecutor idleCloseExecutor;

   private RecordWriter(Path path, long timeToLiveMillis, DataGeneratorFactory generatorFactory) {
      this.currentIdleCloseFuture = null;
      this.writers = null;
      this.batchContainsData = false;
      this.renamed = false;
      this.closeLock = new ReentrantReadWriteLock();
      this.idleCloseExecutor = new ScheduledThreadPoolExecutor(1, (new ThreadFactoryBuilder()).setNameFormat("Idle Close Thread").build());
      this.expires = timeToLiveMillis == Long.MAX_VALUE ? timeToLiveMillis : System.currentTimeMillis() + timeToLiveMillis;
      this.path = path;
      this.generatorFactory = generatorFactory;
      LOG.debug("Path[{}] - Creating", path);
      this.idleTimeout = -1L;
      this.idleCloseExecutor.setRemoveOnCancelPolicy(true);
   }

   public RecordWriter(Path path, long timeToLiveMillis, OutputStream textOutputStream, DataGeneratorFactory generatorFactory, StreamCloseEventHandler streamCloseEventHandler) throws StageException, IOException {
      this(path, timeToLiveMillis, generatorFactory);
      this.textOutputStream = new CountingOutputStream(textOutputStream);
      this.generator = generatorFactory.getGenerator(this.textOutputStream, streamCloseEventHandler);
      this.textFile = true;
      this.idleTimeout = -1L;
   }

   public RecordWriter(Path path, long timeToLiveMillis, SequenceFile.Writer seqWriter, String keyEL, DataGeneratorFactory generatorFactory, Target.Context context) {
      this(path, timeToLiveMillis, generatorFactory);
      this.seqWriter = seqWriter;
      this.keyEL = keyEL;
      this.keyElEval = context.createELEval("keyEl");
      this.elVars = context.createELVars();
      this.key = new Text();
      this.value = new Text();
      this.seqFile = true;
      this.idleTimeout = -1L;
   }

   public RecordWriter(Path path, long timeToLiveMillis, SequenceFile.Writer seqWriter, String keyEL, DataGeneratorFactory generatorFactory, Target.Context context, long idleTimeout) {
      this(path, timeToLiveMillis, generatorFactory);
      this.seqWriter = seqWriter;
      this.keyEL = keyEL;
      this.keyElEval = context.createELEval("keyEl");
      this.elVars = context.createELVars();
      this.key = new Text();
      this.value = new Text();
      this.seqFile = true;
      this.idleTimeout = idleTimeout;
   }

   public Path getPath() {
      return this.path;
   }

   public long getExpiresOn() {
      return this.expires;
   }

   void setActiveRecordWriters(ActiveRecordWriters writers) {
      this.writers = writers;
   }

   void closeLock() {
      this.closeLock.writeLock().lock();
   }

   void closeUnlock() {
      this.closeLock.writeLock().unlock();
   }

   public void write(Record record) throws IdleClosedException, IOException, StageException {
      this.closeLock.readLock().lock();

      try {
         this.throwIfIdleClosed();
         if (IS_TRACE_ENABLED) {
            LOG.trace("Path[{}] - Writing ['{}']", this.path, record.getHeader().getSourceId());
         }

         this.batchContainsData = true;
         if (this.generator != null) {
            this.generator.write(record);
         } else {
            if (this.seqWriter == null) {
               throw new IOException(Utils.format("RecordWriter '{}' is closed", new Object[]{this.path}));
            }

            RecordEL.setRecordInContext(this.elVars, record);
            this.key.set((String)this.keyElEval.eval(this.elVars, this.keyEL, String.class));
            ByteArrayOutputStream baos = new ByteArrayOutputStream(1024);
            DataGenerator dg = this.generatorFactory.getGenerator(baos);
            dg.write(record);
            dg.close();
            this.value.set(new String(baos.toByteArray(), StandardCharsets.UTF_8));
            this.seqWriter.append(this.key, this.value);
         }

         ++this.recordCount;
      } finally {
         this.closeLock.readLock().unlock();
      }

   }

   public void flush() throws IOException {
      this.scheduleIdleClose();
      this.closeLock.readLock().lock();

      try {
         this.throwIfIdleClosed();
         if (IS_TRACE_ENABLED) {
            LOG.trace("Path[{}] - Flushing", this.path);
         }

         if (!this.batchContainsData) {
            return;
         }

         if (this.generator != null) {
            this.generator.flush();
         } else if (this.seqWriter != null) {
            this.seqWriter.hflush();
         }
      } finally {
         this.batchContainsData = false;
         this.closeLock.readLock().unlock();
      }

   }

   public long getLength() throws IOException {
      long length = -1L;
      if (this.generator != null) {
         length = this.textOutputStream.getByteCount();
      } else if (this.seqWriter != null) {
         length = this.seqWriter.getLength();
      }

      return length;
   }

   public long getRecords() {
      return this.recordCount;
   }

   public void close() throws IOException, StageException {
      this.close(false);
   }

   private void close(boolean idleClosed) throws IOException, StageException {
      this.closeLock.writeLock().lock();
      LOG.debug("Path[{}] - Closing", this.path);
      boolean var6 = false;

      boolean cancelled;
      label100: {
         try {
            var6 = true;
            this.throwIfIdleClosed();
            if (this.isClosed()) {
               var6 = false;
               break label100;
            }

            if (this.generator != null) {
               this.generator.close();
            } else if (this.seqWriter != null) {
               this.seqWriter.close();
            }

            this.idleClosed = idleClosed;
            if (idleClosed) {
               if (this.writers != null) {
                  this.writers.release(this, false);
                  var6 = false;
               } else {
                  var6 = false;
               }
            } else {
               var6 = false;
            }
         } finally {
            if (var6) {
               this.generator = null;
               this.seqWriter = null;
               this.textOutputStream = null;
               this.expires = System.currentTimeMillis();
               if (this.currentIdleCloseFuture != null) {
                  LOG.debug("Cancelling idle timeout task");
                  cancelled = this.currentIdleCloseFuture.cancel(false);
                  LOG.debug("Cancelled: {}", cancelled);
               }

               this.closeLock.writeLock().unlock();
               this.idleCloseExecutor.shutdown();
            }
         }

         this.generator = null;
         this.seqWriter = null;
         this.textOutputStream = null;
         this.expires = System.currentTimeMillis();
         if (this.currentIdleCloseFuture != null) {
            LOG.debug("Cancelling idle timeout task");
            cancelled = this.currentIdleCloseFuture.cancel(false);
            LOG.debug("Cancelled: {}", cancelled);
         }

         this.closeLock.writeLock().unlock();
         this.idleCloseExecutor.shutdown();
         return;
      }

      this.generator = null;
      this.seqWriter = null;
      this.textOutputStream = null;
      this.expires = System.currentTimeMillis();
      if (this.currentIdleCloseFuture != null) {
         LOG.debug("Cancelling idle timeout task");
         cancelled = this.currentIdleCloseFuture.cancel(false);
         LOG.debug("Cancelled: {}", cancelled);
      }

      this.closeLock.writeLock().unlock();
      this.idleCloseExecutor.shutdown();
   }

   public void setIdleTimeout(long timeout) {
      this.idleTimeout = timeout;
   }

   private void throwIfIdleClosed() throws IdleClosedException {
      if (this.idleClosed) {
         throw new IdleClosedException(Utils.format("{} was closed because the file was idle for {} seconds.", new Object[]{this.path, this.idleTimeout}));
      }
   }

   public boolean isTextFile() {
      return this.textFile;
   }

   public boolean isSeqFile() {
      return this.seqFile;
   }

   public boolean isClosed() {
      this.closeLock.readLock().lock();
      boolean isClosed = this.generator == null && this.seqWriter == null;
      this.closeLock.readLock().unlock();
      return isClosed;
   }

   public boolean isIdleClosed() {
      return this.idleClosed;
   }

   private void scheduleIdleClose() {
      if (this.idleTimeout > 0L) {
         this.closeLock.writeLock().lock();

         try {
            if (this.batchContainsData) {
               if (this.currentIdleCloseFuture != null && !this.currentIdleCloseFuture.isDone()) {
                  this.currentIdleCloseFuture.cancel(false);
               }

               if (this.idleCloseExecutor != null && !this.idleCloseExecutor.isShutdown()) {
                  this.currentIdleCloseFuture = this.idleCloseExecutor.schedule(new IdleCloseCallable(), this.idleTimeout, TimeUnit.SECONDS);
               }

               return;
            }
         } catch (Exception var5) {
            LOG.warn(Utils.format("Error while attempting to schedule idle closing for path {}", new Object[]{this.path}));
            return;
         } finally {
            this.closeLock.writeLock().unlock();
         }

      }
   }

   public String toString() {
      return Utils.format("RecordWriter[path='{}']", new Object[]{this.path});
   }

   public synchronized void setRenamed(boolean renamed) {
      this.renamed = renamed;
   }

   public synchronized boolean isRenamed() {
      return this.renamed;
   }

   static {
      IS_TRACE_ENABLED = LOG.isTraceEnabled();
   }

   private class IdleCloseCallable implements Callable {
      private IdleCloseCallable() {
      }

      public Void call() throws StageException {
         try {
            if (RecordWriter.this.writers != null) {
               synchronized(RecordWriter.this.writers) {
                  RecordWriter.this.close(true);
               }
            } else {
               RecordWriter.this.close(true);
            }
         } catch (IOException var4) {
            RecordWriter.LOG.error("Error while attempting to close " + RecordWriter.this.getPath().toString(), var4);
         }

         return null;
      }

      // $FF: synthetic method
      IdleCloseCallable(Object x1) {
         this();
      }
   }
}
