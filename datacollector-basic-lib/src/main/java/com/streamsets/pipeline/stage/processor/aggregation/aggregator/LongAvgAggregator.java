package com.streamsets.pipeline.stage.processor.aggregation.aggregator;

import com.streamsets.pipeline.api.impl.Utils;

public class LongAvgAggregator extends SimpleAggregator<LongAvgAggregator, Long> {
   public LongAvgAggregator(String name) {
      super(Long.class, name);
   }

   public AggregatorData createAggregatorData(long timeWindowMillis) {
      return new Data(this.getName(), timeWindowMillis);
   }

   private class Data extends AggregatorData<LongAvgAggregator, Long> {
      private long count;
      private long total;

      public Data(String name, long time) {
         super(name, time);
      }

      public String getName() {
         return LongAvgAggregator.this.getName();
      }

      public synchronized void process(Long value) {
         if (value != null) {
            this.total += value;
            ++this.count;
         }

      }

      public synchronized Long get() {
         return this.count == 0L ? null : (long)Math.rint((double)this.total / (double)this.count);
      }

      public synchronized Aggregator.Aggregatable getAggregatable() {
         return (new LongAvgAggregatable()).setName(this.getName()).setCount(this.count).setTotal(this.total).setAverage(this.get());
      }

      public void aggregate(Aggregator.Aggregatable aggregatable) {
         Utils.checkNotNull(aggregatable, "aggregatable");
         Utils.checkArgument(this.getName().equals(aggregatable.getName()), Utils.formatL("Aggregable '{}' does not match this aggregation '{}", new Object[]{aggregatable.getName(), this.getName()}));
         Utils.checkArgument(aggregatable instanceof LongAvgAggregatable, Utils.formatL("Aggregatable '{}' is a '{}' it should be '{}'", new Object[]{this.getName(), aggregatable.getClass().getSimpleName(), LongAvgAggregatable.class.getSimpleName()}));
         synchronized(this) {
            this.count += ((LongAvgAggregatable)aggregatable).getCount();
            this.total += ((LongAvgAggregatable)aggregatable).getTotal();
         }
      }
   }

   public static class LongAvgAggregatable implements Aggregator.Aggregatable {
      private String name;
      private long count;
      private long total;
      private long average;

      public String getName() {
         return this.name;
      }

      public LongAvgAggregatable setName(String name) {
         this.name = name;
         return this;
      }

      public long getCount() {
         return this.count;
      }

      public LongAvgAggregatable setCount(long count) {
         this.count = count;
         return this;
      }

      public long getTotal() {
         return this.total;
      }

      public LongAvgAggregatable setTotal(long total) {
         this.total = total;
         return this;
      }

      public long getAverage() {
         return this.average;
      }

      public LongAvgAggregatable setAverage(long average) {
         this.average = average;
         return this;
      }
   }
}
