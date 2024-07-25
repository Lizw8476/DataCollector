package com.streamsets.pipeline.stage.common.synapse;

import com.streamsets.pipeline.api.Label;

public enum AzureSynapseInstanceType implements Label {
   DATABASE_WINDOWS_NET("SQL Pool (database.windows.net)", ".database.windows.net"),
   SQL_AZURESYNAPSE_NET("Managed SQL (sql.azuresynapse.net)", ".sql.azuresynapse.net");

   private final String label;
   private final String value;

   private AzureSynapseInstanceType(String label, String value) {
      this.label = label;
      this.value = value;
   }

   public String getLabel() {
      return this.label;
   }

   public String getValue() {
      return this.value;
   }

   // $FF: synthetic method
   private static AzureSynapseInstanceType[] $values() {
      return new AzureSynapseInstanceType[]{DATABASE_WINDOWS_NET, SQL_AZURESYNAPSE_NET};
   }
}
