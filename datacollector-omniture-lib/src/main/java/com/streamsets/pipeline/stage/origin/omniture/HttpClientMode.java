package com.streamsets.pipeline.stage.origin.omniture;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum HttpClientMode implements Label {
   POLLING("Polling");

   private final String label;

   private HttpClientMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static HttpClientMode[] $values() {
      return new HttpClientMode[]{POLLING};
   }
}
