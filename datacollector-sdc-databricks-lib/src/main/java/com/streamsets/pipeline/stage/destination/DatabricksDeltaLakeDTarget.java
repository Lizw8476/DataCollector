package com.streamsets.pipeline.stage.destination;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@StageDef(
   version = 11,
   label = "Databricks Delta Lake",
   description = "Writes data to Databricks Delta Lake tables",
   upgraderDef = "upgrader/DatabricksDeltaLakeDTarget.yaml",
   icon = "deltalake.png",
   onlineHelpRefUrl = "index.html?contextID=task_bv5_3wz_vkb"
)
@GenerateResourceBundle
@ConfigGroups(Groups.class)
@HideConfigs({"config.dataLakeGen2Stage.compressed", "config.s3Stage.compressed", "config.dataLakeGen2Stage.connection.secureConnection", "config.s3Stage.connection.awsConfig.isAssumeRole", "config.s3Stage.connection.awsConfig.roleARN", "config.s3Stage.connection.awsConfig.roleSessionName"})
public class DatabricksDeltaLakeDTarget extends DTarget {
   private static final Logger LOG = LoggerFactory.getLogger(DatabricksDeltaLakeDTarget.class);
   @ConfigDefBean
   public DatabricksDeltaLakeConfigBean config;

   protected Target createTarget() {
      try {
         Class.forName("com.databricks.client.jdbc.Driver");
      } catch (ClassNotFoundException var2) {
         LOG.error("Could not load Simba Spark Driver");
      }

      return new DatabricksDeltaLakeTarget(this.config);
   }
}
