package com.streamsets.pipeline.stage.webclient.common.domain;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum DataInterchangePatternValues implements Label {
   OneStep("One-Step (same endpoint for request and response)");

   private final String label;

   private DataInterchangePatternValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static DataInterchangePatternValues[] $values() {
      return new DataInterchangePatternValues[]{OneStep};
   }
}
