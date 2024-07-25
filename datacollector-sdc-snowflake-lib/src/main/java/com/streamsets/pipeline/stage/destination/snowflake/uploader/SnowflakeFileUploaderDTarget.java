package com.streamsets.pipeline.stage.destination.snowflake.uploader;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.lib.event.WholeFileProcessedEvent;

@StageDef(
   version = 7,
   label = "Snowflake File Uploader",
   description = "Uploads files to an internal Snowflake stage",
   icon = "snowflake.png",
   upgraderDef = "upgrader/SnowflakeFileUploaderDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_uxj_jht_4qb",
   producesEvents = true,
   eventDefs = {WholeFileProcessedEvent.class}
)
@ConfigGroups(com.streamsets.pipeline.stage.destination.snowflake.Groups.class)
@GenerateResourceBundle
@HideConfigs({"config.csv.trimSpaces"})
public class SnowflakeFileUploaderDTarget extends DTarget {
   @ConfigDefBean
   public SnowflakeFileUploaderConfigBean config = new SnowflakeFileUploaderConfigBean();

   protected Target createTarget() {
      return new SnowflakeFileUploaderTarget(this.config);
   }
}
