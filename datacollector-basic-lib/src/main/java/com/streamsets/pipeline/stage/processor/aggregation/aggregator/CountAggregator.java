package com.streamsets.pipeline.stage.processor.aggregation.aggregator;

import com.streamsets.pipeline.api.impl.Utils;

public class CountAggregator extends SimpleAggregator<CountAggregator, Long> {
   public CountAggregator(String name) {
      super(Long.class, name);
   }

   public AggregatorData createAggregatorData(long timeWindowMillis) {
      return new Data(this.getName(), timeWindowMillis);
   }

   private class Data extends AggregatorData<CountAggregator, Long> {
      private long count;

      public Data(String name, long time) {
         super(name, time);
      }

      public String getName() {
         return CountAggregator.this.getName();
      }

      public void process(Long value) {
         if (value != null) {
            synchronized(this) {
               this.count += value;
            }
         }

      }

      public synchronized Long get() {
         return this.count;
      }

      public Aggregator.Aggregatable<CountAggregator> getAggregatable() {
         return (new CounterAggregatable()).setName(this.getName()).setCount(this.get());
      }

      public void aggregate(Aggregator.Aggregatable aggregatable) {
         Utils.checkNotNull(aggregatable, "aggregatable");
         Utils.checkArgument(this.getName().equals(aggregatable.getName()), Utils.formatL("Aggregable '{}' does not match this aggregation '{}", new Object[]{aggregatable.getName(), this.getName()}));
         this.process(((CounterAggregatable)aggregatable).getCount());
      }
   }

   public static class CounterAggregatable implements Aggregator.Aggregatable<CountAggregator> {
      private String name;
      private Long count;

      public String getName() {
         return this.name;
      }

      public CounterAggregatable setName(String name) {
         this.name = name;
         return this;
      }

      public Long getCount() {
         return this.count;
      }

      public CounterAggregatable setCount(Long count) {
         this.count = count;
         return this;
      }
   }
}
