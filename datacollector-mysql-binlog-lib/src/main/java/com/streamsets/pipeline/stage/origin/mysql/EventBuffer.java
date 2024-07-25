package com.streamsets.pipeline.stage.origin.mysql;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EventBuffer {
   private static final Logger LOG = LoggerFactory.getLogger(EventBuffer.class);
   private static final int BUFFER_FACTOR = 2;
   private static final int PUT_WAIT_TIME = 1000;
   private static final long PUT_SLEEP_TIME = 10000L;
   private final ArrayBlockingQueue queue;
   private volatile boolean closed = false;

   public EventBuffer(int batchSize) {
      this.queue = new ArrayBlockingQueue(batchSize * 2);
   }

   public EnrichedEvent poll(long timeout, TimeUnit unit) {
      EnrichedEvent enrichedEvent = null;

      try {
         enrichedEvent = (EnrichedEvent)this.queue.poll(timeout, unit);
      } catch (InterruptedException var6) {
         if (LOG.isTraceEnabled()) {
            LOG.trace("Process interrupted while getting event to buffer. Reason: {}", var6, var6);
            Thread.currentThread().interrupt();
         }
      }

      return enrichedEvent;
   }

   public boolean put(EnrichedEvent event) {
      boolean put = false;
      if (this.closed) {
         LOG.error("Attempt to put event to closed buffer. Rejecting event.");
      } else {
         while(!put && !this.closed) {
            try {
               put = this.queue.offer(event, 1000L, TimeUnit.MILLISECONDS);
               if (!put) {
                  Thread.sleep(10000L);
               }
            } catch (InterruptedException var4) {
               if (LOG.isTraceEnabled()) {
                  LOG.trace("Process interrupted while putting event to buffer. Reason: {}", var4, var4);
               }

               Thread.currentThread().interrupt();
               put = false;
            }
         }
      }

      return put;
   }

   public int size() {
      return this.queue.size();
   }

   public void open() {
      this.closed = false;
   }

   public void close() {
      this.closed = true;
   }

   public void clear() {
      this.queue.clear();
   }
}
