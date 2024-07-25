package com.streamsets.pipeline.stage.destination.hdfs.writer;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.hdfs.common.Errors;
import java.io.IOException;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.DelayQueue;
import java.util.concurrent.Delayed;
import java.util.concurrent.TimeUnit;
import org.apache.hadoop.fs.FileSystem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ActiveRecordWriters {
   private static final Logger LOG = LoggerFactory.getLogger(ActiveRecordWriters.class);
   private static final boolean IS_TRACE_ENABLED;
   private final RecordWriterManager manager;
   @VisibleForTesting
   Map writers = new HashMap();
   private Queue cutOffQueue = new DelayQueue();

   public ActiveRecordWriters(RecordWriterManager manager) {
      this.manager = manager;
   }

   public void commitOldFiles(FileSystem fs) throws IOException, StageException {
      this.manager.commitOldFiles(fs);
   }

   public void purge() throws IOException, StageException {
      if (IS_TRACE_ENABLED) {
         LOG.trace("Purge");
      }

      for(DelayedRecordWriter delayedWriter = (DelayedRecordWriter)this.cutOffQueue.poll(); delayedWriter != null; delayedWriter = (DelayedRecordWriter)this.cutOffQueue.poll()) {
         if (!delayedWriter.getWriter().isClosed()) {
            if (IS_TRACE_ENABLED) {
               LOG.trace("Purging '{}'", delayedWriter.getWriter().getPath());
            }

            synchronized(this) {
               this.writers.remove(delayedWriter.getWriter().getPath().toString());
            }

            this.manager.commitWriter(delayedWriter.getWriter());
         }
      }

   }

   public RecordWriter get(Date now, Date recordDate, Record record) throws StageException, IOException {
      String path = null;
      RecordWriter writer = null;

      try {
         path = this.manager.getPath(recordDate, record).toString();
      } catch (IllegalArgumentException var11) {
         throw new OnRecordErrorException(Errors.HADOOPFS_64, new Object[]{var11.getMessage(), var11});
      }

      synchronized(this) {
         writer = (RecordWriter)this.writers.get(path);
      }

      if (writer != null && this.manager.shouldRoll(writer, record)) {
         this.release(writer, true);
         writer = null;
      }

      if (writer == null) {
         writer = this.manager.getWriter(now, recordDate, record);
         if (writer != null) {
            if (IS_TRACE_ENABLED) {
               LOG.trace("Got '{}'", writer.getPath());
            }

            writer.setActiveRecordWriters(this);
            synchronized(this) {
               this.writers.put(path, writer);
            }

            this.cutOffQueue.add(new DelayedRecordWriter(writer));
         }
      }

      return writer;
   }

   public RecordWriterManager getWriterManager() {
      return this.manager;
   }

   @VisibleForTesting
   public int getActiveWritersCount() {
      return this.cutOffQueue.size();
   }

   public synchronized void release(RecordWriter writer, boolean roll) throws StageException, IOException {
      writer.closeLock();

      try {
         if (roll || writer.isIdleClosed() || this.manager.isOverThresholds(writer)) {
            if (IS_TRACE_ENABLED) {
               LOG.trace("Release '{}'", writer.getPath());
            }

            this.writers.remove(writer.getPath().toString());
            this.manager.commitWriter(writer);
         }
      } finally {
         writer.closeUnlock();
      }

      this.purge();
   }

   public synchronized void flushAll() throws StageException {
      if (IS_TRACE_ENABLED) {
         LOG.trace("Flush all '{}'", this.toString());
      }

      Iterator var1 = this.writers.values().iterator();

      while(var1.hasNext()) {
         RecordWriter writer = (RecordWriter)var1.next();
         if (!writer.isClosed()) {
            try {
               writer.flush();
            } catch (IOException var5) {
               String msg = Utils.format("Flush failed on file : '{}'", new Object[]{writer.getPath().toString()});
               LOG.error(msg);
               throw new StageException(Errors.HADOOPFS_58, new Object[]{writer.getPath().toString(), var5});
            }
         }
      }

   }

   public synchronized void closeAll() throws StageException {
      if (IS_TRACE_ENABLED) {
         LOG.trace("Close all '{}'", this.toString());
      }

      if (this.writers != null) {
         Iterator var1 = this.writers.values().iterator();

         while(var1.hasNext()) {
            RecordWriter writer = (RecordWriter)var1.next();
            writer.closeLock();

            try {
               if (!writer.isClosed()) {
                  this.manager.commitWriter(writer);
               }
            } catch (IOException var8) {
               String msg = Utils.format("Error closing writer {} : {}", new Object[]{writer, var8});
               LOG.warn(msg, var8);
            } finally {
               writer.closeUnlock();
            }
         }
      }

      this.writers = null;
      this.cutOffQueue = null;
   }

   static {
      IS_TRACE_ENABLED = LOG.isTraceEnabled();
   }

   private static class DelayedRecordWriter implements Delayed {
      private final RecordWriter writer;

      public DelayedRecordWriter(RecordWriter writer) {
         this.writer = writer;
      }

      public long getDelay(TimeUnit unit) {
         return unit.convert(this.writer.getExpiresOn() - System.currentTimeMillis(), TimeUnit.MILLISECONDS);
      }

      public int compareTo(Delayed o) {
         long diff = this.writer.getExpiresOn() - ((DelayedRecordWriter)o).writer.getExpiresOn();
         return diff > 0L ? 1 : (diff < 0L ? -1 : 0);
      }

      public boolean equals(Delayed o) {
         return this.compareTo(o) == 0;
      }

      public RecordWriter getWriter() {
         return this.writer;
      }

      public String toString() {
         return Utils.format("DelayedRecordWriter[path='{}' expiresInSecs='{}'", new Object[]{this.writer.getPath(), this.getDelay(TimeUnit.SECONDS)});
      }
   }
}
