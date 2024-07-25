package com.streamsets.pipeline.stage.conf.datawarehouse;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum AzureDataWarehouseGroups implements Label {
   DATA_WAREHOUSE_CONNECTION("Azure Synapse SQL"),
   DATALAKE("Azure Staging"),
   TABLE_DEF("Table Definition"),
   DATA("Data"),
   DATA_TYPES("Data Types");

   private final String label;

   private AzureDataWarehouseGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static AzureDataWarehouseGroups[] $values() {
      return new AzureDataWarehouseGroups[]{DATA_WAREHOUSE_CONNECTION, DATALAKE, TABLE_DEF, DATA, DATA_TYPES};
   }
}
