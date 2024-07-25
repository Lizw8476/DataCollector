package com.streamsets.pipeline.cluster;

import com.streamsets.pipeline.impl.OffsetAndResult;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

public class DataChannel {
   private final BlockingQueue dataQueue = new ArrayBlockingQueue(1);

   public boolean offer(OffsetAndResult batch, long timeout, TimeUnit unit) throws InterruptedException {
      return this.dataQueue.offer(batch, timeout, unit);
   }

   public OffsetAndResult take(long timeout, TimeUnit unit) throws InterruptedException {
      return (OffsetAndResult)this.dataQueue.poll(timeout, unit);
   }
}
