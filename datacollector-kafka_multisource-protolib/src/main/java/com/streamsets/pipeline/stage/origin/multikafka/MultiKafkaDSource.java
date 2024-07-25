package com.streamsets.pipeline.stage.origin.multikafka;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.RawSource;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;

@StageDef(
   version = 13,
   label = "Kafka Multitopic Consumer",
   description = "Reads data from multiple topics of a Kafka Broker",
   execution = {ExecutionMode.STANDALONE},
   icon = "kafka.png",
   recordsByRef = true,
   upgrader = MultiKafkaSourceUpgrader.class,
   upgraderDef = "upgrader/MultiKafkaDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_ost_3n4_x1b",
   tags = {"Kafka", "Consumer", "Multitopic"}
)
@RawSource(
   rawSourcePreviewer = MultiKafkaRawSourcePreviewer.class,
   mimeType = "*/*"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class MultiKafkaDSource extends DPushSource {
   @ConfigDefBean
   public MultiKafkaBeanConfig conf;

   protected PushSource createPushSource() {
      return new MultiKafkaSource(this.conf);
   }
}
