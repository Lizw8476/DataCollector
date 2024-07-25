package com.streamsets.pipeline.stage.processor.aggregation.aggregator;

import com.streamsets.pipeline.api.impl.Utils;

public class DoubleSumAggregator extends SimpleAggregator<DoubleSumAggregator, Double> {
   public DoubleSumAggregator(String name) {
      super(Double.class, name);
   }

   public AggregatorData createAggregatorData(long timeWindowMillis) {
      return new Data(this.getName(), timeWindowMillis);
   }

   private class Data extends AggregatorData<DoubleSumAggregator, Double> {
      private double sum;
      private long count;

      public Data(String name, long time) {
         super(name, time);
      }

      public String getName() {
         return DoubleSumAggregator.this.getName();
      }

      public void process(Double value) {
         if (value != null) {
            synchronized(this) {
               this.sum += value;
               ++this.count;
            }
         }

      }

      public synchronized Double get() {
         return this.count == 0L ? null : this.sum;
      }

      public Aggregator.Aggregatable getAggregatable() {
         DoubleSumAggregatable aggregatable = (new DoubleSumAggregatable()).setName(this.getName());
         synchronized(this) {
            aggregatable.setCount(this.count).setSum(this.sum);
            return aggregatable;
         }
      }

      public void aggregate(Aggregator.Aggregatable aggregatable) {
         Utils.checkNotNull(aggregatable, "aggregatable");
         Utils.checkArgument(this.getName().equals(aggregatable.getName()), Utils.formatL("Aggregable '{}' does not match this aggregation '{}", new Object[]{aggregatable.getName(), this.getName()}));
         Utils.checkArgument(aggregatable instanceof DoubleSumAggregatable, Utils.formatL("Aggregatable '{}' is a '{}' it should be '{}'", new Object[]{this.getName(), aggregatable.getClass().getSimpleName(), DoubleSumAggregatable.class.getSimpleName()}));
         synchronized(this) {
            this.sum += ((DoubleSumAggregatable)aggregatable).getSum();
            this.count = (long)((double)this.count + ((DoubleSumAggregatable)aggregatable).getCount());
         }
      }
   }

   public static class DoubleSumAggregatable implements Aggregator.Aggregatable {
      private String name;
      private double sum;
      private long count;

      public String getName() {
         return this.name;
      }

      public DoubleSumAggregatable setName(String name) {
         this.name = name;
         return this;
      }

      public double getSum() {
         return this.sum;
      }

      public double getCount() {
         return (double)this.count;
      }

      public DoubleSumAggregatable setSum(double sum) {
         this.sum = sum;
         return this;
      }

      public DoubleSumAggregatable setCount(long count) {
         this.count = count;
         return this;
      }
   }
}
