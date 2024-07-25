package com.streamsets.datacollector.metrics;

import com.codahale.metrics.Gauge;
import java.util.Comparator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListMap;

public class MapGauge implements Gauge {
   private final Map stateMap;

   public MapGauge(Comparator comparator) {
      if (comparator == null) {
         this.stateMap = new ConcurrentHashMap();
      } else {
         this.stateMap = new ConcurrentSkipListMap(comparator);
      }

   }

   public Map getValue() {
      return this.stateMap;
   }
}
