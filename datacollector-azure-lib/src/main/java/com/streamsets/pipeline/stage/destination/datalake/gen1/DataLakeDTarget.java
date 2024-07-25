package com.streamsets.pipeline.stage.destination.datalake.gen1;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;

/** @deprecated */
@StageDef(
   version = 3,
   label = "Azure Data Lake Storage Gen1",
   description = "Writes data to Azure Data Lake Storage Gen1",
   icon = "data-lake-store-gen1.png",
   beta = true,
   producesEvents = true,
   upgraderDef = "upgrader/DataLakeDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_nx5_4t5_5hb"
)
@ConfigGroups(DataLakeTargetGroups.class)
@HideConfigs({"dataLakeConfig.hdfsUri", "dataLakeConfig.hdfsUser", "dataLakeConfig.hdfsKerberos", "dataLakeConfig.hdfsConfDir", "dataLakeConfig.hdfsConfigs"})
@Deprecated
@GenerateResourceBundle
public class DataLakeDTarget extends DTarget {
   @ConfigDefBean
   public DataLakeTargetConfig dataLakeConfig;

   protected Target createTarget() {
      return new DataLakeTarget(this.dataLakeConfig);
   }
}
