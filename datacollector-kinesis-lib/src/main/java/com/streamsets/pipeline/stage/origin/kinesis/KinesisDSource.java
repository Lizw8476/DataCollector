package com.streamsets.pipeline.stage.origin.kinesis;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;

@StageDef(
   version = 10,
   label = "Kinesis Consumer",
   description = "Reads data from Kinesis",
   icon = "kinesis_multithreaded.png",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   resetOffset = true,
   upgrader = KinesisSourceUpgrader.class,
   upgraderDef = "upgrader/KinesisDSource.yaml",
   tags = {"AWS", "Amazon", "Kinesis", "Consumer"},
   onlineHelpRefUrl = "index.html?contextID=task_p4b_vv4_yr"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class KinesisDSource extends DPushSource {
   @ConfigDefBean(
      groups = {"KINESIS", "ADVANCED", "LEASE_TABLE", "DATA_FORMAT"}
   )
   public KinesisConsumerConfigBean kinesisConfig;

   protected PushSource createPushSource() {
      return new KinesisSource(this.kinesisConfig);
   }
}
