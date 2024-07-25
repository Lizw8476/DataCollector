package com.streamsets.datacollector.restapi.bean;

public enum MetricTypeJson {
   GAUGE,
   COUNTER,
   HISTOGRAM,
   METER,
   TIMER;

   // $FF: synthetic method
   private static MetricTypeJson[] $values() {
      return new MetricTypeJson[]{GAUGE, COUNTER, HISTOGRAM, METER, TIMER};
   }
}
