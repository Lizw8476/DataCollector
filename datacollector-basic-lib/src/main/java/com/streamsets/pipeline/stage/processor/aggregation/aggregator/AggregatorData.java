package com.streamsets.pipeline.stage.processor.aggregation.aggregator;

public abstract class AggregatorData<A extends Aggregator, T> {
   private final String name;
   private long time;

   public AggregatorData(String name, long time) {
      this.name = name;
      this.time = time;
   }

   public String getName() {
      return this.name;
   }

   public long getTime() {
      return this.time;
   }

   public void setTime(long time) {
      this.time = time;
   }

   public abstract void process(T var1);

   public abstract T get();

   public abstract Aggregator.Aggregatable<A> getAggregatable();

   public abstract void aggregate(Aggregator.Aggregatable<A> var1);
}
