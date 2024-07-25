package com.streamsets.datacollector.config;

public enum MetricType {
   GAUGE,
   COUNTER,
   HISTOGRAM,
   METER,
   TIMER;

   // $FF: synthetic method
   private static MetricType[] $values() {
      return new MetricType[]{GAUGE, COUNTER, HISTOGRAM, METER, TIMER};
   }
}
