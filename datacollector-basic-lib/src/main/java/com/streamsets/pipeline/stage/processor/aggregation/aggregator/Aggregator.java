package com.streamsets.pipeline.stage.processor.aggregation.aggregator;

public abstract class Aggregator<A extends Aggregator, T> {
   private final String name;
   private final Class<? extends  Number> valueType;
   private AggregatorDataProvider dataProvider;

   public Aggregator(Class valueType, String name) {
      this.valueType = valueType;
      this.name = name;
   }

   public Class getValueType() {
      return this.valueType;
   }

   public String getName() {
      return this.name;
   }

   abstract AggregatorData createAggregatorData(long var1);

   void setDataProvider(AggregatorDataProvider dataProvider) {
      this.dataProvider = dataProvider;
   }

   AggregatorDataProvider getDataProvider() {
      return this.dataProvider;
   }

   protected AggregatorData<A, T> getData() {
      return this.getDataProvider().getData(this);
   }

   public T get() {
      return this.getData().get();
   }

   public Aggregatable<A> getAggregatable() {
      return this.getData().getAggregatable();
   }

   public void aggregate(Aggregatable<A> aggregatable) {
      this.getData().aggregate(aggregatable);
   }

   public String toString() {
      Object value = this.getDataProvider() != null && this.getData() != null ? this.getData().get() : "null";
      return this.getClass().getSimpleName() + "{name='" + this.getName() + "', current=" + value + '}';
   }

   public String toStringObject() {
      return super.toString();
   }

   public interface Aggregatable<A> {
      default String getType() {
         return this.getClass().getSimpleName();
      }

      String getName();
   }
}
