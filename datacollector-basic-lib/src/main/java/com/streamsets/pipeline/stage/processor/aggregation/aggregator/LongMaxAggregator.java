package com.streamsets.pipeline.stage.processor.aggregation.aggregator;

import com.streamsets.pipeline.api.impl.Utils;

public class LongMaxAggregator extends SimpleAggregator<LongMaxAggregator, Long> {
   public LongMaxAggregator(String name) {
      super(Long.class, name);
   }

   public AggregatorData<LongMaxAggregator, Long> createAggregatorData(long timeWindowMillis) {
      return new Data(this.getName(), timeWindowMillis);
   }

   private class Data extends AggregatorData<LongMaxAggregator, Long> {
      private Long current;

      public Data(String name, long time) {
         super(name, time);
      }

      public String getName() {
         return LongMaxAggregator.this.getName();
      }

      public void process(Long value) {
         if (value != null) {
            synchronized(this) {
               if (this.current == null) {
                  this.current = value;
               } else if (value > this.current) {
                  this.current = value;
               }
            }
         }

      }

      public synchronized Long get() {
         return this.current;
      }

      public Aggregator.Aggregatable getAggregatable() {
         return (new LongMaxAggregatable()).setName(this.getName()).setMax(this.get());
      }

      public void aggregate(Aggregator.Aggregatable aggregatable) {
         Utils.checkNotNull(aggregatable, "aggregatable");
         Utils.checkArgument(this.getName().equals(aggregatable.getName()), Utils.formatL("Aggregable '{}' does not match this aggregation '{}", new Object[]{aggregatable.getName(), this.getName()}));
         Utils.checkArgument(aggregatable instanceof LongMaxAggregatable, Utils.formatL("Aggregatable '{}' is a '{}' it should be '{}'", new Object[]{this.getName(), aggregatable.getClass().getSimpleName(), LongMaxAggregatable.class.getSimpleName()}));
         this.process(((LongMaxAggregatable)aggregatable).getMax());
      }
   }

   public static class LongMaxAggregatable implements Aggregator.Aggregatable {
      private String name;
      private long max;

      public String getName() {
         return this.name;
      }

      public LongMaxAggregatable setName(String name) {
         this.name = name;
         return this;
      }

      public long getMax() {
         return this.max;
      }

      public LongMaxAggregatable setMax(long max) {
         this.max = max;
         return this;
      }
   }
}
