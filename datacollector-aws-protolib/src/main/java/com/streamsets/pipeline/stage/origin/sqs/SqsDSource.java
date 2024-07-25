package com.streamsets.pipeline.stage.origin.sqs;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;
import com.streamsets.pipeline.api.service.ServiceConfiguration;
import com.streamsets.pipeline.api.service.ServiceDependency;
import com.streamsets.pipeline.api.service.dataformats.DataFormatParserService;

@StageDef(
   version = 6,
   label = "Amazon SQS Consumer",
   description = "Reads messages from Amazon SQS",
   icon = "sqs.png",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   resetOffset = true,
   onlineHelpRefUrl = "index.html?contextID=task_jxn_nnm_5bb",
   upgrader = SqsUpgrader.class,
   upgraderDef = "upgrader/SqsDSource.yaml",
   services = {@ServiceDependency(
   service = DataFormatParserService.class,
   configuration = {@ServiceConfiguration(
   name = "displayFormats",
   value = "AVRO,BINARY,DELIMITED,JSON,LOG,PROTOBUF,SDC_JSON,TEXT,XML"
)}
)},
   tags = {"Amazon", "AWS", "SQS", "Consumer"}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class SqsDSource extends DPushSource {
   @ConfigDefBean(
      groups = {"SQS", "ADVANCED"}
   )
   public SqsConsumerConfigBean sqsConfig;

   protected PushSource createPushSource() {
      return new SqsConsumer(this.sqsConfig);
   }
}
