package com.streamsets.pipeline.stage.webclient.common.domain;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum GroupingStyleValues implements Label {
   Record("One Request per Record"),
   Batch("One Request per Batch");

   private final String label;

   private GroupingStyleValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static GroupingStyleValues[] $values() {
      return new GroupingStyleValues[]{Record, Batch};
   }
}
