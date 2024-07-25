package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum KeytabSource implements Label {
   PROPERTIES_FILE("Transformer Configuration File"),
   PIPELINE("Pipeline Configuration - File"),
   PIPELINE_CREDENTIAL_STORE("Pipeline Configuration - Credential Store");

   private final String label;

   private KeytabSource(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static KeytabSource[] $values() {
      return new KeytabSource[]{PROPERTIES_FILE, PIPELINE, PIPELINE_CREDENTIAL_STORE};
   }
}
