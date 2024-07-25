package com.streamsets.pipeline.stage.processor.aggregation.aggregator;

import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.processor.aggregation.WindowType;
import java.lang.reflect.Constructor;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

public class Aggregators {
   private static final Set AGGREGATOR_CLASSES = ImmutableSet.of(CountAggregator.class, DoubleAvgAggregator.class, LongAvgAggregator.class, DoubleMinAggregator.class, LongMinAggregator.class, DoubleMaxAggregator.class, new Class[]{LongMaxAggregator.class, DoubleStdDevAggregator.class, DoubleSumAggregator.class, LongSumAggregator.class});
   private static final Map CONSTRUCTORS = new HashMap();
   private final AggregatorDataProvider dataProvider;
   private boolean started;
   private boolean stopped;

   static Constructor getConstructor(Class klass) {
      try {
         return klass.getConstructor(String.class);
      } catch (Exception var2) {
         throw new RuntimeException(var2);
      }
   }

   public Aggregators(int windowsToKeep, WindowType windowType) {
      this.dataProvider = new AggregatorDataProvider(windowsToKeep, windowType);
   }

   public AggregatorDataProvider getDataProvider() {
      return this.dataProvider;
   }

   public SimpleAggregator createSimple(String name, Class klass) {
      Utils.checkState(!this.started, "Already started");

      try {
         SimpleAggregator aggregator = (SimpleAggregator)((Constructor)CONSTRUCTORS.get(klass)).newInstance(name);
         this.dataProvider.addAggregator(aggregator);
         aggregator.setDataProvider(this.dataProvider);
         return aggregator;
      } catch (Exception var4) {
         throw new RuntimeException(var4);
      }
   }

   Class getAggregatorUnit(Class klass) {
      try {
         SimpleAggregator aggregator = (SimpleAggregator)((Constructor)CONSTRUCTORS.get(klass)).newInstance("forAggregatorTypeDiscoveryOnly");
         return aggregator.getValueType();
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }
   }

   AggregatorData createAggregatorData(Class klass, String name, long timeWindowMillis) {
      try {
         SimpleAggregator aggregator = (SimpleAggregator)((Constructor)CONSTRUCTORS.get(klass)).newInstance(name);
         return aggregator.createAggregatorData(timeWindowMillis);
      } catch (Exception var6) {
         throw new RuntimeException(var6);
      }
   }

   public GroupByAggregator createGroupBy(String name, Class aKlass) {
      Utils.checkState(!this.started, "Already started");
      GroupByAggregator aggregator = new GroupByAggregator(name, aKlass, this);
      this.dataProvider.addAggregator(aggregator);
      aggregator.setDataProvider(this.dataProvider);
      return aggregator;
   }

   public void start(long newDataWindowEndTimeMillis) {
      Utils.checkState(!this.started, "Already started");
      Utils.checkState(!this.stopped, "Already stopped");
      this.dataProvider.start(newDataWindowEndTimeMillis);
      this.started = true;
   }

   public Map stop() {
      Utils.checkState(this.started, "Already started");
      Utils.checkState(!this.stopped, "Already stopped");
      Map aggregatorDataMap = this.dataProvider.stop();
      this.stopped = true;
      return aggregatorDataMap;
   }

   public Map roll(long newDataWindowEndTimeMillis) {
      Utils.checkState(this.started, "Not started");
      Utils.checkState(!this.stopped, "Already stopped");
      return this.dataProvider.roll(newDataWindowEndTimeMillis);
   }

   static {
      Iterator var0 = AGGREGATOR_CLASSES.iterator();

      while(var0.hasNext()) {
         Class klass = (Class)var0.next();
         CONSTRUCTORS.put(klass, getConstructor(klass));
      }

   }
}
