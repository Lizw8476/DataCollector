package com.streamsets.pipeline.stage.devtest;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum RandomDataGeneratorGroups implements Label {
   DATA_GENERATOR("Data Generator");

   private final String label;

   private RandomDataGeneratorGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static RandomDataGeneratorGroups[] $values() {
      return new RandomDataGeneratorGroups[]{DATA_GENERATOR};
   }
}
