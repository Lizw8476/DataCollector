package com.streamsets.pipeline.stage.common.synapse;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum AzureSynapseConnectionGroups implements Label {
   SYNAPSE("Azure Synapse SQL");

   private final String label;

   private AzureSynapseConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static AzureSynapseConnectionGroups[] $values() {
      return new AzureSynapseConnectionGroups[]{SYNAPSE};
   }
}
