package com.streamsets.pipeline.stage.origin.pulsarmultithread;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;
import com.streamsets.pipeline.api.service.ServiceConfiguration;
import com.streamsets.pipeline.api.service.ServiceDependency;
import com.streamsets.pipeline.api.service.dataformats.DataFormatParserService;
import com.streamsets.pipeline.lib.pulsar.config.PulsarGroups;
import com.streamsets.pipeline.stage.origin.lib.BasicConfig;
import com.streamsets.pipeline.stage.origin.lib.MessageConfig;

@StageDef(
   version = 1,
   label = "Pulsar Consumer",
   description = "Read data from Pulsar topics",
   icon = "pulsar.png",
   recordsByRef = true,
   upgraderDef = "upgrader/MultiPulsarDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_qjf_1pn_mtb",
   services = {@ServiceDependency(
   service = DataFormatParserService.class,
   configuration = {@ServiceConfiguration(
   name = "displayFormats",
   value = "AVRO,BINARY,DATAGRAM,DELIMITED,JSON,LOG,PROTOBUF,SDC_JSON,TEXT,XML"
)}
)},
   tags = {"Pulsar", "Consumer", "Multitopic"}
)
@ConfigGroups(PulsarGroups.class)
@GenerateResourceBundle
public class PulsarDSourceMultiThread extends DPushSource {
   @ConfigDefBean(
      groups = {"PULSAR"}
   )
   public BasicConfig basicConfig;
   @ConfigDefBean(
      groups = {"PULSAR"}
   )
   public MessageConfig messageConfig;
   @ConfigDefBean
   public PulsarSourceMultiThreadConfig pulsarConfig;

   protected PushSource createPushSource() {
      return new PulsarSourceMultiThread(this.basicConfig, this.messageConfig, this.pulsarConfig);
   }
}
