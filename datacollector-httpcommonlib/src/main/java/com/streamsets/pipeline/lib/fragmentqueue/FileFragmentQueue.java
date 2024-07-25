package com.streamsets.pipeline.lib.fragmentqueue;

import com.google.common.annotations.VisibleForTesting;
import com.squareup.tape.QueueFile;
import com.streamsets.pipeline.api.Stage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FileFragmentQueue implements FragmentQueue {
   private static final Logger LOG = LoggerFactory.getLogger(FileFragmentQueue.class);
   private File file;
   private QueueFile queueFile;
   private AtomicLong queueFileSize = new AtomicLong(0L);
   private AtomicInteger lostFragments;
   private long maxQueueFileSize;

   public FileFragmentQueue(long maxFileSizeMB) {
      this.maxQueueFileSize = maxFileSizeMB * 1000L * 1000L;
   }

   private File getFile() {
      return this.file;
   }

   private QueueFile getQueueFile() {
      return this.queueFile;
   }

   private AtomicLong getQueueFileSize() {
      return this.queueFileSize;
   }

   @VisibleForTesting
   long getMaxQueueFileSize() {
      return this.maxQueueFileSize;
   }

   public List init(Stage.Context context) {
      List issues = new ArrayList();

      try {
         this.file = File.createTempFile("sdc-fragments", ".queueFile");
         if (!this.getFile().delete()) {
            issues.add(context.createConfigIssue("", "", Errors.FRAGMENT_CACHE_WRITER_00, new Object[]{this.getFile().getAbsolutePath()}));
         }

         this.queueFile = new QueueFile(this.getFile());
         this.queueFileSize = new AtomicLong(0L);
      } catch (IOException var4) {
         issues.add(context.createConfigIssue("", "", Errors.FRAGMENT_CACHE_WRITER_01, new Object[]{var4.toString()}));
      }

      this.lostFragments = new AtomicInteger(0);
      return issues;
   }

   public void destroy() {
      if (this.getQueueFile() != null) {
         try {
            this.getQueueFile().close();
            if (!this.file.delete()) {
               LOG.warn("Could not delete queue file '{}' on destroy", this.getFile().getAbsolutePath());
            }
         } catch (IOException var2) {
            LOG.warn("Error deleting queue file '{}' on destroy: {}", new Object[]{this.getFile().getAbsolutePath(), var2.toString(), var2});
         }
      }

   }

   public int getMaxFragmentSizeKB() {
      return (int)(this.maxQueueFileSize / 1000L);
   }

   public void write(List fragments) throws IOException {
      int lost = 0;
      Iterator var3 = fragments.iterator();

      while(var3.hasNext()) {
         byte[] fragment = (byte[])var3.next();
         if (this.getQueueFileSize().get() + (long)fragment.length < this.getMaxQueueFileSize()) {
            this.getQueueFile().add(fragment);
            this.getQueueFileSize().addAndGet((long)fragment.length);
         } else {
            ++lost;
         }
      }

      if (lost > 0) {
         this.lostFragments.addAndGet(lost);
         LOG.warn("Lost '{}' fragments, file queue full at '{}MB'", lost, this.getMaxQueueFileSize() / 1000L / 1000L);
      }

   }

   public int getLostFragmentsCountAndReset() {
      return this.lostFragments.getAndSet(0);
   }

   public List poll(int maxFragments) throws IOException {
      List fragments = null;

      byte[] data;
      do {
         data = this.getQueueFile().peek();
         if (data != null) {
            this.getQueueFile().remove();
            if (fragments == null) {
               fragments = new ArrayList();
            }

            fragments.add(data);
         }
      } while(data != null && fragments.size() < maxFragments);

      return fragments;
   }

   public List poll(int maxFragments, long waitTimeMillis) throws IOException, InterruptedException {
      long start = System.currentTimeMillis();

      List fragments;
      for(fragments = this.poll(maxFragments); fragments == null && System.currentTimeMillis() - start <= waitTimeMillis; fragments = this.poll(maxFragments)) {
         Thread.sleep(50L);
      }

      return fragments;
   }
}
