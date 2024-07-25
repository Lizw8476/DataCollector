package com.streamsets.pipeline.stage.processor.aggregation.aggregator;

import com.streamsets.pipeline.api.impl.Utils;

public class DoubleAvgAggregator extends SimpleAggregator<DoubleAvgAggregator, Double> {
   public DoubleAvgAggregator(String name) {
      super(Double.class, name);
   }

   public AggregatorData createAggregatorData(long timeWindowMillis) {
      return new Data(this.getName(), timeWindowMillis);
   }

   private class Data extends AggregatorData<DoubleAvgAggregator, Double> {
      private long count;
      private double total;

      public Data(String name, long time) {
         super(name, time);
      }

      public String getName() {
         return DoubleAvgAggregator.this.getName();
      }

      public void process(Double value) {
         if (value != null) {
            synchronized(this) {
               this.total += value;
               ++this.count;
            }
         }

      }

      public synchronized Double get() {
         return this.count == 0L ? null : this.total / (double)this.count;
      }

      public Aggregator.Aggregatable getAggregatable() {
         DoubleAvgAggregatable aggregatable = (new DoubleAvgAggregatable()).setName(this.getName());
         synchronized(this) {
            aggregatable.setCount(this.count).setTotal(this.total).setAverage(this.get());
            return aggregatable;
         }
      }

      public void aggregate(Aggregator.Aggregatable aggregatable) {
         Utils.checkNotNull(aggregatable, "aggregatable");
         Utils.checkArgument(this.getName().equals(aggregatable.getName()), Utils.formatL("Aggregable '{}' does not match this aggregation '{}", new Object[]{aggregatable.getName(), this.getName()}));
         Utils.checkArgument(aggregatable instanceof DoubleAvgAggregatable, Utils.formatL("Aggregatable '{}' is a '{}' it should be '{}'", new Object[]{this.getName(), aggregatable.getClass().getSimpleName(), DoubleAvgAggregatable.class.getSimpleName()}));
         synchronized(this) {
            this.count += ((DoubleAvgAggregatable)aggregatable).getCount();
            this.total += ((DoubleAvgAggregatable)aggregatable).getTotal();
         }
      }
   }

   public static class DoubleAvgAggregatable implements Aggregator.Aggregatable {
      private String name;
      private long count;
      private double total;
      private double average;

      public String getName() {
         return this.name;
      }

      public DoubleAvgAggregatable setName(String name) {
         this.name = name;
         return this;
      }

      public long getCount() {
         return this.count;
      }

      public DoubleAvgAggregatable setCount(long count) {
         this.count = count;
         return this;
      }

      public double getTotal() {
         return this.total;
      }

      public DoubleAvgAggregatable setTotal(double total) {
         this.total = total;
         return this;
      }

      public double getAverage() {
         return this.average;
      }

      public DoubleAvgAggregatable setAverage(double average) {
         this.average = average;
         return this;
      }
   }
}
