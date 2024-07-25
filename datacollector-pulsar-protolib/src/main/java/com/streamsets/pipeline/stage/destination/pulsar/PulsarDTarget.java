package com.streamsets.pipeline.stage.destination.pulsar;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.api.service.ServiceConfiguration;
import com.streamsets.pipeline.api.service.ServiceDependency;
import com.streamsets.pipeline.api.service.dataformats.DataFormatGeneratorService;
import com.streamsets.pipeline.lib.pulsar.config.PulsarGroups;

@StageDef(
   version = 6,
   label = "Pulsar Producer",
   description = "Writes data to Pulsar topics",
   icon = "pulsar.png",
   recordsByRef = true,
   upgrader = PulsarTargetUpgrader.class,
   upgraderDef = "upgrader/PulsarDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_j5s_lpc_r2b",
   services = {@ServiceDependency(
   service = DataFormatGeneratorService.class,
   configuration = {@ServiceConfiguration(
   name = "displayFormats",
   value = "AVRO,BINARY,DATAGRAM,DELIMITED,JSON,LOG,PROTOBUF,SDC_JSON,TEXT,XML"
)}
)}
)
@ConfigGroups(PulsarGroups.class)
@GenerateResourceBundle
public class PulsarDTarget extends DTarget {
   @ConfigDefBean
   public PulsarTargetConfig pulsarConfig;

   protected Target createTarget() {
      return new PulsarTarget(this.pulsarConfig, new PulsarMessageProducerFactoryImpl());
   }
}
