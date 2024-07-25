package com.streamsets.pipeline.stage.processor.aggregation.aggregator;

import com.streamsets.pipeline.api.impl.Utils;

public class DoubleMinAggregator extends SimpleAggregator<DoubleMinAggregator, Double> {
   public DoubleMinAggregator(String name) {
      super(Double.class, name);
   }

   public AggregatorData createAggregatorData(long timeWindowMillis) {
      return new Data(this.getName(), timeWindowMillis);
   }

   private class Data extends AggregatorData<DoubleMinAggregator, Double> {
      private Double current;

      public Data(String name, long time) {
         super(name, time);
      }

      public String getName() {
         return DoubleMinAggregator.this.getName();
      }

      public void process(Double value) {
         if (value != null) {
            synchronized(this) {
               if (this.current == null) {
                  this.current = value;
               } else if (value < this.current) {
                  this.current = value;
               }
            }
         }

      }

      public synchronized Double get() {
         return this.current;
      }

      public Aggregator.Aggregatable getAggregatable() {
         return (new DoubleMinAggregatable()).setName(this.getName()).setMin(this.get());
      }

      public void aggregate(Aggregator.Aggregatable aggregatable) {
         Utils.checkNotNull(aggregatable, "aggregatable");
         Utils.checkArgument(this.getName().equals(aggregatable.getName()), Utils.formatL("Aggregable '{}' does not match this aggregation '{}", new Object[]{aggregatable.getName(), this.getName()}));
         Utils.checkArgument(aggregatable instanceof DoubleMinAggregatable, Utils.formatL("Aggregatable '{}' is a '{}' it should be '{}'", new Object[]{this.getName(), aggregatable.getClass().getSimpleName(), DoubleMinAggregatable.class.getSimpleName()}));
         this.process(((DoubleMinAggregatable)aggregatable).getMin());
      }
   }

   public static class DoubleMinAggregatable implements Aggregator.Aggregatable {
      private String name;
      private double min;

      public String getName() {
         return this.name;
      }

      public DoubleMinAggregatable setName(String name) {
         this.name = name;
         return this;
      }

      public double getMin() {
         return this.min;
      }

      public DoubleMinAggregatable setMin(double min) {
         this.min = min;
         return this;
      }
   }
}
