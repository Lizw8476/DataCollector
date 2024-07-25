package com.streamsets.pipeline.stage.origin.jdbc.cdc.messaging;

import com.lmax.disruptor.EventFactory;
import com.lmax.disruptor.WaitStrategy;
import com.lmax.disruptor.dsl.Disruptor;
import com.lmax.disruptor.dsl.ProducerType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.threading.OracleCDCOriginBasicExecutor;
import java.util.Iterator;
import java.util.concurrent.atomic.AtomicBoolean;

public class OracleCDCOriginDisruptor extends Disruptor {
   private final AtomicBoolean active = new AtomicBoolean(true);
   private final OracleCDCOriginBasicExecutor executor;

   public OracleCDCOriginDisruptor(EventFactory eventFactory, int ringBufferSize, OracleCDCOriginBasicExecutor executor, ProducerType producerType, WaitStrategy waitStrategy) {
      super(eventFactory, ringBufferSize, executor, producerType, waitStrategy);
      this.executor = executor;
   }

   public boolean isActive() {
      return this.active.get();
   }

   public void activate() {
      this.active.set(true);
   }

   public void deactivate() {
      this.active.set(false);
   }

   public void halt() {
      try {
         LogVault.info("(teardown) - Halting Disruptor");
         super.halt();
      } catch (Throwable var5) {
         LogVault.info("(teardown) - Failed to halt Disruptor", var5);
      }

      try {
         LogVault.info("(teardown) - Shutting down Disruptor");
         Iterator var1 = this.executor.getThreads().iterator();

         while(var1.hasNext()) {
            Thread thread = (Thread)var1.next();

            try {
               thread.interrupt();
            } catch (Throwable var4) {
            }
         }
      } catch (Throwable var6) {
         LogVault.info("(teardown) - Failed to shutdown Disruptor", var6);
      }

   }
}
