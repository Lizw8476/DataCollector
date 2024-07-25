package com.streamsets.pipeline.stage.processor.aggregation.aggregator;

public abstract class SimpleAggregator<A extends SimpleAggregator, T> extends Aggregator<A, T>  {
   protected SimpleAggregator(Class<? extends Number> type, String name) {
      super(type, name);
   }

   public void process(T value) {
      this.getData().process(value);
   }
}
