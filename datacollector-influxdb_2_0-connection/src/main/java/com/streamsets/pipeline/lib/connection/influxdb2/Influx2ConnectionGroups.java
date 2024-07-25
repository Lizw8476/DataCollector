package com.streamsets.pipeline.lib.connection.influxdb2;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Influx2ConnectionGroups implements Label {
   INFLUX("InfluxDB");

   private final String label;

   private Influx2ConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Influx2ConnectionGroups[] $values() {
      return new Influx2ConnectionGroups[]{INFLUX};
   }
}
