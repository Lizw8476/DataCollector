package com.streamsets.pipeline.stage.devtest.rawdata;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum RawDataSourceGroups implements Label {
   RAW("Raw Data"),
   EVENT("Event Data");

   private final String label;

   private RawDataSourceGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static RawDataSourceGroups[] $values() {
      return new RawDataSourceGroups[]{RAW, EVENT};
   }
}
