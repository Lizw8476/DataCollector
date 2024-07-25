package com.streamsets.pipeline.stage.common.synapse;

import com.streamsets.pipeline.api.Label;

public enum AzureSynapseAuthMethod implements Label {
   SQL_SERVER_LOGIN("SQL Login"),
   AZURE_ACTIVE_DIRECTORY("Azure Active Directory Authentication");

   private final String label;

   private AzureSynapseAuthMethod(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static AzureSynapseAuthMethod[] $values() {
      return new AzureSynapseAuthMethod[]{SQL_SERVER_LOGIN, AZURE_ACTIVE_DIRECTORY};
   }
}
