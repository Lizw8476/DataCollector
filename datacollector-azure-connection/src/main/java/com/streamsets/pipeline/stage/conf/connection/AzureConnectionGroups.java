package com.streamsets.pipeline.stage.conf.connection;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum AzureConnectionGroups implements Label {
   AZURE("Azure");

   private final String label;

   private AzureConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static AzureConnectionGroups[] $values() {
      return new AzureConnectionGroups[]{AZURE};
   }
}
