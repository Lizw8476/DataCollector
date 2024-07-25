package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum CompressionLibrary implements Label {
   AUTODETECT("Detect for each file or archive"),
   SNAPPY("Snappy (Airlift Snappy)");

   private final String label;

   private CompressionLibrary(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static CompressionLibrary[] $values() {
      return new CompressionLibrary[]{AUTODETECT, SNAPPY};
   }
}
