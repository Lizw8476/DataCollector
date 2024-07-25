package com.streamsets.pipeline.stage.connection.elasticsearch;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum SecurityMode implements Label {
   BASIC("Basic"),
   AWSSIGV4("AWS Signature V4");

   private final String label;

   private SecurityMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static SecurityMode[] $values() {
      return new SecurityMode[]{BASIC, AWSSIGV4};
   }
}
