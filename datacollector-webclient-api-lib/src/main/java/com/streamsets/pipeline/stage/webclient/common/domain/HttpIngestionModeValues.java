package com.streamsets.pipeline.stage.webclient.common.domain;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum HttpIngestionModeValues implements Label {
   Streaming("Streaming"),
   Polling("Polling"),
   Batch("Batch");

   private final String label;

   private HttpIngestionModeValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static HttpIngestionModeValues[] $values() {
      return new HttpIngestionModeValues[]{Streaming, Polling, Batch};
   }
}
