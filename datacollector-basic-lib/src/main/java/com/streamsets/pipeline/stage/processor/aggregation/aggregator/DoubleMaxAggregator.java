package com.streamsets.pipeline.stage.processor.aggregation.aggregator;

import com.streamsets.pipeline.api.impl.Utils;

public class DoubleMaxAggregator extends SimpleAggregator<DoubleMaxAggregator, Double> {
   public DoubleMaxAggregator(String name) {
      super(Double.class, name);
   }

   public AggregatorData createAggregatorData(long timeWindowMillis) {
      return new Data(this.getName(), timeWindowMillis);
   }

   private class Data extends AggregatorData<DoubleMaxAggregator, Double> {
      private Double current;

      public Data(String name, long time) {
         super(name, time);
      }

      public String getName() {
         return DoubleMaxAggregator.this.getName();
      }

      public void process(Double value) {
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

      public synchronized Double get() {
         return this.current;
      }

      public Aggregator.Aggregatable getAggregatable() {
         return (new DoubleMaxAggregatable()).setName(this.getName()).setMax(this.get());
      }

      public void aggregate(Aggregator.Aggregatable aggregatable) {
         Utils.checkNotNull(aggregatable, "aggregatable");
         Utils.checkArgument(this.getName().equals(aggregatable.getName()), Utils.formatL("Aggregable '{}' does not match this aggregation '{}", new Object[]{aggregatable.getName(), this.getName()}));
         Utils.checkArgument(aggregatable instanceof DoubleMaxAggregatable, Utils.formatL("Aggregatable '{}' is a '{}' it should be '{}'", new Object[]{this.getName(), aggregatable.getClass().getSimpleName(), DoubleMaxAggregatable.class.getSimpleName()}));
         this.process(((DoubleMaxAggregatable)aggregatable).getMax());
      }
   }

   public static class DoubleMaxAggregatable implements Aggregator.Aggregatable<DoubleMaxAggregator> {
      private String name;
      private double max;

      public String getName() {
         return this.name;
      }

      public DoubleMaxAggregatable setName(String name) {
         this.name = name;
         return this;
      }

      public double getMax() {
         return this.max;
      }

      public DoubleMaxAggregatable setMax(double max) {
         this.max = max;
         return this;
      }
   }
}
