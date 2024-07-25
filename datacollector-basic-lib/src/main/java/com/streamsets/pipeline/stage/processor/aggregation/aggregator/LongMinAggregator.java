package com.streamsets.pipeline.stage.processor.aggregation.aggregator;

import com.streamsets.pipeline.api.impl.Utils;

public class LongMinAggregator extends SimpleAggregator<LongMinAggregator, Long> {
   public LongMinAggregator(String name) {
      super(Long.class, name);
   }

   public AggregatorData<LongMinAggregator, Long> createAggregatorData(long timeWindowMillis) {
      return new Data(this.getName(), timeWindowMillis);
   }

   private class Data extends AggregatorData<LongMinAggregator, Long> {
      private Long current;

      public Data(String name, long time) {
         super(name, time);
      }

      public String getName() {
         return LongMinAggregator.this.getName();
      }

      public void process(Long value) {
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

      public synchronized Long get() {
         return this.current;
      }

      public Aggregator.Aggregatable getAggregatable() {
         return (new LongMinAggregatable()).setName(this.getName()).setMin(this.get());
      }

      public void aggregate(Aggregator.Aggregatable aggregatable) {
         Utils.checkNotNull(aggregatable, "aggregatable");
         Utils.checkArgument(this.getName().equals(aggregatable.getName()), Utils.formatL("Aggregable '{}' does not match this aggregation '{}", new Object[]{aggregatable.getName(), this.getName()}));
         Utils.checkArgument(aggregatable instanceof LongMinAggregatable, Utils.formatL("Aggregatable '{}' is a '{}' it should be '{}'", new Object[]{this.getName(), aggregatable.getClass().getSimpleName(), LongMinAggregatable.class.getSimpleName()}));
         this.process(((LongMinAggregatable)aggregatable).getMin());
      }
   }

   public static class LongMinAggregatable implements Aggregator.Aggregatable {
      private String name;
      private long min;

      public String getName() {
         return this.name;
      }

      public LongMinAggregatable setName(String name) {
         this.name = name;
         return this;
      }

      public long getMin() {
         return this.min;
      }

      public LongMinAggregatable setMin(long min) {
         this.min = min;
         return this;
      }
   }
}
