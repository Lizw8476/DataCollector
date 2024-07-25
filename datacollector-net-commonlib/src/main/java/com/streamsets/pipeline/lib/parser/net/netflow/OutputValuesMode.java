package com.streamsets.pipeline.lib.parser.net.netflow;

import com.streamsets.pipeline.api.Label;

public enum OutputValuesMode implements Label {
   RAW_ONLY("Raw only"),
   INTERPRETED_ONLY("Interpreted only"),
   RAW_AND_INTERPRETED("Raw and interpreted");

   private final String label;

   private OutputValuesMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static OutputValuesMode[] $values() {
      return new OutputValuesMode[]{RAW_ONLY, INTERPRETED_ONLY, RAW_AND_INTERPRETED};
   }
}
