package com.streamsets.pipeline.stage.processor.jdbcmetadata;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import com.streamsets.pipeline.stage.destination.jdbc.Groups;

@StageDef(
   version = 3,
   label = "PostgreSQL Metadata",
   description = "Create/alter tables in PostgreSQL to match record structure",
   icon = "rdbms.png",
   upgraderDef = "upgrader/JdbcMetadataDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_lpv_zsh_qcb"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
@HideConfigs({"conf.hikariConfigBean.readOnly", "conf.hikariConfigBean.autoCommit"})
public class JdbcMetadataDProcessor extends DProcessor {
   @ConfigDefBean
   public JdbcMetadataConfigBean conf;

   protected Processor createProcessor() {
      return new JdbcMetadataProcessor(this.conf);
   }
}
