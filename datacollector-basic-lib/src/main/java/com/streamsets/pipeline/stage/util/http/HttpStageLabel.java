package com.streamsets.pipeline.stage.util.http;

import com.streamsets.pipeline.api.Label;

public enum HttpStageLabel implements Label {
   ORIGIN("origin"),
   DESTINATION("destination"),
   PROCESSOR("processor");

   private final String label;

   private HttpStageLabel(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static HttpStageLabel[] $values() {
      return new HttpStageLabel[]{ORIGIN, DESTINATION, PROCESSOR};
   }
}
