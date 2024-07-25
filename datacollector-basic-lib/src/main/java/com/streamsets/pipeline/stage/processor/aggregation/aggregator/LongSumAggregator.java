package com.streamsets.pipeline.stage.processor.aggregation.aggregator;

import com.streamsets.pipeline.api.impl.Utils;

public class LongSumAggregator extends SimpleAggregator<LongSumAggregator, Long> {
   public LongSumAggregator(String name) {
      super(Long.class, name);
   }

   public AggregatorData<LongSumAggregator, Long> createAggregatorData(long timeWindowMillis) {
      return new Data(this.getName(), timeWindowMillis);
   }

   private class Data extends AggregatorData<LongSumAggregator, Long> {
      private long sum;
      private long count;

      public Data(String name, long time) {
         super(name, time);
      }

      public String getName() {
         return LongSumAggregator.this.getName();
      }

      public void process(Long value) {
         if (value != null) {
            synchronized(this) {
               this.sum += value;
               ++this.count;
            }
         }

      }

      public synchronized Long get() {
         return this.count == 0L ? null : this.sum;
      }

      public Aggregator.Aggregatable getAggregatable() {
         LongSumAggregatable aggregatable = (new LongSumAggregatable()).setName(this.getName());
         synchronized(this) {
            aggregatable.setCount(this.count).setSum(this.sum);
            return aggregatable;
         }
      }

      public void aggregate(Aggregator.Aggregatable aggregatable) {
         Utils.checkNotNull(aggregatable, "aggregatable");
         Utils.checkArgument(this.getName().equals(aggregatable.getName()), Utils.formatL("Aggregable '{}' does not match this aggregation '{}", new Object[]{aggregatable.getName(), this.getName()}));
         Utils.checkArgument(aggregatable instanceof LongSumAggregatable, Utils.formatL("Aggregatable '{}' is a '{}' it should be '{}'", new Object[]{this.getName(), aggregatable.getClass().getSimpleName(), LongSumAggregatable.class.getSimpleName()}));
         synchronized(this) {
            this.sum += ((LongSumAggregatable)aggregatable).getSum();
            this.count = (long)((double)this.count + ((LongSumAggregatable)aggregatable).getCount());
         }
      }
   }

   public static class LongSumAggregatable implements Aggregator.Aggregatable {
      private String name;
      private long sum;
      private long count;

      public String getName() {
         return this.name;
      }

      public LongSumAggregatable setName(String name) {
         this.name = name;
         return this;
      }

      public long getSum() {
         return this.sum;
      }

      public double getCount() {
         return (double)this.count;
      }

      public LongSumAggregatable setSum(long sum) {
         this.sum = sum;
         return this;
      }

      public LongSumAggregatable setCount(long count) {
         this.count = count;
         return this;
      }
   }
}
