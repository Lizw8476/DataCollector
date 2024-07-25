package com.streamsets.pipeline.stage.destination.kinesis;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.stage.destination.lib.ToOriginResponseConfig;

@StageDef(
   version = 11,
   label = "Kinesis Producer",
   description = "Writes data to Amazon Kinesis",
   icon = "kinesis.png",
   upgrader = KinesisTargetUpgrader.class,
   upgraderDef = "upgrader/KinesisDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_q2j_ml4_yr",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EDGE, ExecutionMode.EMR_BATCH},
   tags = {"Amazon", "AWS", "Kinesis", "Producer"}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
@HideConfigs({"kinesisConfig.connection.proxyConfig.connectionTimeout", "kinesisConfig.connection.proxyConfig.socketTimeout", "kinesisConfig.connection.proxyConfig.retryCount", "kinesisConfig.connection.proxyConfig.useProxy"})
public class KinesisDTarget extends DTarget {
   @ConfigDefBean(
      groups = {"KINESIS", "DATA_FORMAT"}
   )
   public KinesisProducerConfigBean kinesisConfig;
   @ConfigDefBean(
      groups = {"RESPONSE"}
   )
   public ToOriginResponseConfig responseConf = new ToOriginResponseConfig();

   protected Target createTarget() {
      return new KinesisTarget(this.kinesisConfig, this.responseConf);
   }
}
