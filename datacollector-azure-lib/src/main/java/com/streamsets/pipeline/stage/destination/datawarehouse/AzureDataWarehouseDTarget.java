package com.streamsets.pipeline.stage.destination.datawarehouse;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.stage.conf.datawarehouse.AzureDataWarehouseGroups;
import com.streamsets.pipeline.stage.conf.datawarehouse.AzureDataWarehouseTargetConfig;

@StageDef(
   version = 6,
   label = "Azure Synapse SQL",
   description = "Loads data to Azure Synapse SQL",
   icon = "azure-synapse.png",
   onlineHelpRefUrl = "index.html?contextID=task_kkh_p4n_r3b",
   upgraderDef = "upgrader/AzureDataWarehouseDTarget.yaml"
)
@ConfigGroups(AzureDataWarehouseGroups.class)
@GenerateResourceBundle
public class AzureDataWarehouseDTarget extends DTarget {
   @ConfigDefBean
   public AzureDataWarehouseTargetConfig config;

   protected Target createTarget() {
      return new AzureDataWarehouseTarget(this.config);
   }
}
