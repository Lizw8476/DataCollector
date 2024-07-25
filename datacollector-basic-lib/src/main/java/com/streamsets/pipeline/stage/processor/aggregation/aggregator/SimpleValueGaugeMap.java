package com.streamsets.pipeline.stage.processor.aggregation.aggregator;

import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Lists;
import com.streamsets.pipeline.stage.processor.aggregation.WindowType;
import java.util.AbstractMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;

public class SimpleValueGaugeMap extends AbstractMap {
   private final WindowType windowType;
   private final SimpleAggregator aggregator;

   public SimpleValueGaugeMap(WindowType windowType, SimpleAggregator aggregator) {
      this.windowType = windowType;
      this.aggregator = aggregator;
   }

   public boolean isEmpty() {
      return false;
   }

   public Set entrySet() {
      List<AggregatorDataProvider.DataWindow> list = this.aggregator.getDataProvider().getDataWindows();
      Object entrySet;
      if (this.windowType == WindowType.ROLLING) {
         entrySet = new LinkedHashSet(Lists.transform(list, (input) -> {
            return new GaugeMapEntry(input, this.aggregator);
         }));
      } else {
         long endTimeMillis = ((AggregatorDataProvider.DataWindow)list.get(list.size() - 1)).getEndTimeMillis();
         AggregatorData aggregatorData = this.aggregator.createAggregatorData(endTimeMillis);
         Iterator var6 = list.iterator();

         while(var6.hasNext()) {
            AggregatorDataProvider.DataWindow dataWindow = (AggregatorDataProvider.DataWindow)var6.next();
            aggregatorData.aggregate(dataWindow.getData(this.aggregator).getAggregatable());
         }

         String key = Long.toString(endTimeMillis);
         Object value = aggregatorData.get();
         entrySet = ImmutableSet.of(new GaugeMapEntry(key, value));
      }

      return (Set)entrySet;
   }

   public Object getOrDefault(Object key, Object defaultValue) {
      return null;
   }

   public void forEach(BiConsumer action) {
      throw new UnsupportedOperationException();
   }

   public void replaceAll(BiFunction function) {
      throw new UnsupportedOperationException();
   }

   public Object putIfAbsent(Object key, Object value) {
      throw new UnsupportedOperationException();
   }

   public boolean remove(Object key, Object value) {
      throw new UnsupportedOperationException();
   }

   public boolean replace(Object key, Object oldValue, Object newValue) {
      throw new UnsupportedOperationException();
   }

   public Object replace(Object key, Object value) {
      throw new UnsupportedOperationException();
   }

   public Object computeIfAbsent(Object key, Function mappingFunction) {
      throw new UnsupportedOperationException();
   }

   public Object computeIfPresent(Object key, BiFunction remappingFunction) {
      throw new UnsupportedOperationException();
   }

   public Object compute(Object key, BiFunction remappingFunction) {
      throw new UnsupportedOperationException();
   }

   public Object merge(Object key, Object value, BiFunction remappingFunction) {
      throw new UnsupportedOperationException();
   }

   private static class GaugeMapEntry implements Map.Entry {
      private final String key;
      private final Object value;

      public GaugeMapEntry(String key, Object value) {
         this.key = key;
         this.value = value;
      }

      public GaugeMapEntry(AggregatorDataProvider.DataWindow dataWindow, Aggregator aggregator) {
         this(Long.toString(dataWindow.getEndTimeMillis()), dataWindow.getData(aggregator).get());
      }

      public Object getKey() {
         return this.key;
      }

      public Object getValue() {
         return this.value;
      }

      public Object setValue(Object value) {
         throw new UnsupportedOperationException();
      }
   }
}
