package com.streamsets.pipeline.stage.processor.hive;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum HMPDataFormat implements Label {
   AVRO("Avro"),
   PARQUET("Parquet");

   private String label;

   private HMPDataFormat(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static HMPDataFormat[] $values() {
      return new HMPDataFormat[]{AVRO, PARQUET};
   }
}
