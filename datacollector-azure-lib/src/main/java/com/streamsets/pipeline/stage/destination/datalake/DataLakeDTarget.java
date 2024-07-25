package com.streamsets.pipeline.stage.destination.datalake;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.lib.event.WholeFileProcessedEvent;

/** @deprecated */
@StageDef(
   version = 1,
   label = "Azure Data Lake Storage (Legacy)",
   description = "Writes data to Azure Data Lake Storage (Legacy)",
   icon = "data-lake-store-gen1.png",
   producesEvents = true,
   beta = true,
   eventDefs = {WholeFileProcessedEvent.class},
   upgraderDef = "upgrader/DataLakeDTargetLegacy.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_jfl_nf4_zx"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
@Deprecated
public class DataLakeDTarget extends DTarget {
   @ConfigDefBean(
      groups = {"DATALAKE", "DATA_FORMAT"}
   )
   public DataLakeConfigBean dataLakeConfig;

   protected Target createTarget() {
      return new DataLakeTarget(this.dataLakeConfig);
   }
}
