package com.streamsets.pipeline.stage.destination.jms;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.api.service.ServiceConfiguration;
import com.streamsets.pipeline.api.service.ServiceDependency;
import com.streamsets.pipeline.api.service.dataformats.DataFormatGeneratorService;
import com.streamsets.pipeline.lib.jms.config.InitialContextFactory;

@StageDef(
   version = 5,
   label = "JMS Producer",
   description = "Write data to a JMS MQ.",
   icon = "jms.png",
   upgrader = JmsTargetUpgrader.class,
   upgraderDef = "upgrader/JmsDTarget.yaml",
   recordsByRef = true,
   onlineHelpRefUrl = "index.html?contextID=task_udk_yw5_n1b",
   services = {@ServiceDependency(
   service = DataFormatGeneratorService.class,
   configuration = {@ServiceConfiguration(
   name = "displayFormats",
   value = "AVRO,BINARY,DELIMITED,JSON,PROTOBUF,SDC_JSON,TEXT,XML"
)}
)}
)
@ConfigGroups(JmsTargetGroups.class)
@GenerateResourceBundle
public class JmsDTarget extends DTarget {
   @ConfigDefBean
   public JmsTargetConfig jmsTargetConfig;

   protected Target createTarget() {
      return new JmsTarget(this.jmsTargetConfig, new JmsMessageProducerFactoryImpl(), new InitialContextFactory());
   }
}
