package com.streamsets.pipeline.lib.salesforce;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum ReplayOption implements Label {
   NEW_EVENTS("New events, broadcast after the pipeline starts"),
   ALL_EVENTS("All events, including any broadcast in the past 24 hours");

   private final String label;

   private ReplayOption(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static ReplayOption[] $values() {
      return new ReplayOption[]{NEW_EVENTS, ALL_EVENTS};
   }
}
