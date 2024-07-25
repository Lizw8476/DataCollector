package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.lmax.disruptor.BlockingWaitStrategy;
import com.lmax.disruptor.BusySpinWaitStrategy;
import com.lmax.disruptor.SleepingWaitStrategy;
import com.lmax.disruptor.YieldingWaitStrategy;
import com.streamsets.pipeline.api.Label;
import java.util.function.Supplier;

public enum RingBufferWaitStrategyValues implements Label {
   BLOCKING("Blocking", BlockingWaitStrategy::new),
   SLEEPING("Sleeping", SleepingWaitStrategy::new),
   YIELDING("Yielding", YieldingWaitStrategy::new),
   BUSY_SPIN("Busy Spin", BusySpinWaitStrategy::new);

   private final String label;
   private final Supplier strategy;

   private RingBufferWaitStrategyValues(String label, Supplier strategy) {
      this.label = label;
      this.strategy = strategy;
   }

   public String getLabel() {
      return this.label;
   }

   public Supplier getStrategy() {
      return this.strategy;
   }

   // $FF: synthetic method
   private static RingBufferWaitStrategyValues[] $values() {
      return new RingBufferWaitStrategyValues[]{BLOCKING, SLEEPING, YIELDING, BUSY_SPIN};
   }
}
