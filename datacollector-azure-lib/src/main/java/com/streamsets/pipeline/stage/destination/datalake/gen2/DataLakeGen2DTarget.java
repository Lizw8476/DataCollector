package com.streamsets.pipeline.stage.destination.datalake.gen2;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;

@StageDef(
   version = 2,
   label = "Azure Data Lake Storage Gen2",
   description = "Writes data to Azure Data Lake Storage Gen2",
   icon = "data-lake-store-gen2.png",
   producesEvents = true,
   upgrader = DataLakeGen2TargetUpgrader.class,
   onlineHelpRefUrl = "index.html?contextID=task_vk2_j45_rhb"
)
@ConfigGroups(DataLakeGen2TargetGroups.class)
@HideConfigs({"dataLakeGen2TargetConfig.hdfsUri", "dataLakeGen2TargetConfig.hdfsUser", "dataLakeGen2TargetConfig.hdfsKerberos", "dataLakeGen2TargetConfig.hdfsConfDir", "dataLakeGen2TargetConfig.hdfsConfigs", "dataLakeGen2TargetConfig.hdfsConfigs"})
@GenerateResourceBundle
public class DataLakeGen2DTarget extends DTarget {
   @ConfigDefBean
   public DataLakeGen2TargetConfigBean dataLakeGen2TargetConfig;

   protected Target createTarget() {
      return new DataLakeGen2Target(this.dataLakeGen2TargetConfig);
   }
}
