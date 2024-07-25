package com.streamsets.pipeline.lib.connection.influxdb;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum InfluxConnectionGroups implements Label {
   INFLUX("InfluxDB");

   private final String label;

   private InfluxConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static InfluxConnectionGroups[] $values() {
      return new InfluxConnectionGroups[]{INFLUX};
   }
}
