package com.streamsets.pipeline.stage.processor.aggregation.aggregator;

import com.streamsets.pipeline.api.impl.Utils;

public class DoubleStdDevAggregator extends SimpleAggregator<DoubleStdDevAggregator, Double> {
   public DoubleStdDevAggregator(String name) {
      super(Double.class, name);
   }

   public AggregatorData createAggregatorData(long timeWindowMillis) {
      return new Data(this.getName(), timeWindowMillis);
   }

   private class Data extends AggregatorData<DoubleStdDevAggregator, Double> {
      private long count;
      private double total;
      private double totalSquare;

      public Data(String name, long time) {
         super(name, time);
      }

      public String getName() {
         return DoubleStdDevAggregator.this.getName();
      }

      public void process(Double value) {
         if (value != null) {
            synchronized(this) {
               ++this.count;
               this.total += value;
               this.totalSquare += value * value;
            }
         }

      }

      public synchronized Double get() {
         return this.count < 2L ? -1.0 : Math.sqrt(((double)this.count * this.totalSquare - this.total * this.total) / (double)(this.count * (this.count - 1L)));
      }

      public Aggregator.Aggregatable getAggregatable() {
         DoubleStdDevAggregatable aggregatable = (new DoubleStdDevAggregatable()).setName(this.getName());
         synchronized(this) {
            aggregatable.setCount(this.count).setTotal(this.total).setTotalSquare(this.totalSquare).setStdDev(this.get());
            return aggregatable;
         }
      }

      public void aggregate(Aggregator.Aggregatable aggregatable) {
         Utils.checkNotNull(aggregatable, "aggregatable");
         Utils.checkArgument(this.getName().equals(aggregatable.getName()), Utils.formatL("Aggregable '{}' does not match this aggregation '{}", new Object[]{aggregatable.getName(), this.getName()}));
         Utils.checkArgument(aggregatable instanceof DoubleStdDevAggregatable, Utils.formatL("Aggregatable '{}' is a '{}' it should be '{}'", new Object[]{this.getName(), aggregatable.getClass().getSimpleName(), DoubleStdDevAggregatable.class.getSimpleName()}));
         synchronized(this) {
            this.count += ((DoubleStdDevAggregatable)aggregatable).getCount();
            this.total += ((DoubleStdDevAggregatable)aggregatable).getTotal();
            this.totalSquare += ((DoubleStdDevAggregatable)aggregatable).getTotalSquare();
         }
      }
   }

   public static class DoubleStdDevAggregatable implements Aggregator.Aggregatable {
      private String name;
      private long count;
      private double total;
      private double totalSquare;
      private double stdDev;

      public String getName() {
         return this.name;
      }

      public DoubleStdDevAggregatable setName(String name) {
         this.name = name;
         return this;
      }

      public long getCount() {
         return this.count;
      }

      public DoubleStdDevAggregatable setCount(long count) {
         this.count = count;
         return this;
      }

      public double getTotal() {
         return this.total;
      }

      public DoubleStdDevAggregatable setTotal(double total) {
         this.total = total;
         return this;
      }

      public double getTotalSquare() {
         return this.totalSquare;
      }

      public DoubleStdDevAggregatable setTotalSquare(double totalSquare) {
         this.totalSquare = totalSquare;
         return this;
      }

      public double getStdDev() {
         return this.stdDev;
      }

      public DoubleStdDevAggregatable setStdDev(double stdDev) {
         this.stdDev = stdDev;
         return this;
      }
   }
}
