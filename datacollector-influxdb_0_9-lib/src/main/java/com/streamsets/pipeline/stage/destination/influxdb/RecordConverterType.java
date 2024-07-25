package com.streamsets.pipeline.stage.destination.influxdb;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum RecordConverterType implements Label {
   COLLECTD("collectd"),
   CUSTOM("Custom Mappings");

   private final String label;

   private RecordConverterType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static RecordConverterType[] $values() {
      return new RecordConverterType[]{COLLECTD, CUSTOM};
   }
}
