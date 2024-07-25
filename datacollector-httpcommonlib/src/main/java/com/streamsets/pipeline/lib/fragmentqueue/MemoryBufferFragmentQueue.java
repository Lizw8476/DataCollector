package com.streamsets.pipeline.lib.fragmentqueue;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.Stage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MemoryBufferFragmentQueue implements FragmentQueue {
   private static final Logger LOG = LoggerFactory.getLogger(MemoryBufferFragmentQueue.class);
   private final int maxMemQueueFragments;
   private final BlockingQueue dataQueue;
   private final FragmentQueue fragmentQueue;
   private volatile boolean running;
   private Thread writerThread;
   private AtomicInteger lostFragments;
   private volatile long lastMemoryPoll;

   public MemoryBufferFragmentQueue(int maxMemQueueFragments, FragmentQueue fragmentQueue) {
      this.maxMemQueueFragments = maxMemQueueFragments;
      this.fragmentQueue = fragmentQueue;
      this.dataQueue = new ArrayBlockingQueue(maxMemQueueFragments);
   }

   public List init(Stage.Context context) {
      List issues = this.fragmentQueue.init(context);
      if (issues.isEmpty()) {
         this.running = true;
         this.writerThread = new Thread(this.getWriterRunnable());
         this.writerThread.setName("MemoryBufferFragmentQueueWriter");
         this.writerThread.setDaemon(true);
         this.writerThread.start();
      }

      this.lostFragments = new AtomicInteger(0);
      return issues;
   }

   @VisibleForTesting
   Runnable getWriterRunnable() {
      return new Runnable() {
         public void run() {
            List list = new ArrayList(1);
            list.add(null);

            try {
               for(; MemoryBufferFragmentQueue.this.running; MemoryBufferFragmentQueue.this.lastMemoryPoll = System.currentTimeMillis()) {
                  try {
                     byte[] fragment = (byte[])MemoryBufferFragmentQueue.this.dataQueue.poll(100L, TimeUnit.MILLISECONDS);
                     if (fragment != null) {
                        list.set(0, fragment);
                        MemoryBufferFragmentQueue.this.fragmentQueue.write(list);
                     }
                  } catch (InterruptedException var3) {
                  }
               }
            } catch (Exception var4) {
            }

         }
      };
   }

   @VisibleForTesting
   long getLastMemoryPoll() {
      return this.lastMemoryPoll;
   }

   public void destroy() {
      this.running = false;
      this.writerThread.interrupt();
      this.fragmentQueue.destroy();
   }

   public int getMaxFragmentSizeKB() {
      return this.fragmentQueue.getMaxFragmentSizeKB();
   }

   public void write(List fragments) throws IOException {
      int lost = 0;
      Iterator var3 = fragments.iterator();

      while(var3.hasNext()) {
         byte[] fragment = (byte[])var3.next();
         if (!this.dataQueue.offer(fragment)) {
            ++lost;
         }
      }

      if (lost > 0) {
         this.lostFragments.addAndGet(lost);
         LOG.warn("Lost '{}' fragments, memory queue full at '{}'", lost, this.maxMemQueueFragments);
      }

   }

   public int getLostFragmentsCountAndReset() {
      return this.lostFragments.getAndSet(0) + this.fragmentQueue.getLostFragmentsCountAndReset();
   }

   public List poll(int maxFragments) throws IOException {
      return this.fragmentQueue.poll(maxFragments);
   }

   public List poll(int maxFragments, long waitTimeMillis) throws IOException, InterruptedException {
      return this.fragmentQueue.poll(maxFragments, waitTimeMillis);
   }
}
