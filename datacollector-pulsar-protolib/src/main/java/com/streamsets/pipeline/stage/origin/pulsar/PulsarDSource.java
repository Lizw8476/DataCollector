package com.streamsets.pipeline.stage.origin.pulsar;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DSourceOffsetCommitter;
import com.streamsets.pipeline.api.service.ServiceConfiguration;
import com.streamsets.pipeline.api.service.ServiceDependency;
import com.streamsets.pipeline.api.service.dataformats.DataFormatParserService;
import com.streamsets.pipeline.lib.pulsar.PulsarMessageConsumerFactoryImpl;
import com.streamsets.pipeline.lib.pulsar.PulsarMessageConverterImpl;
import com.streamsets.pipeline.lib.pulsar.config.PulsarGroups;
import com.streamsets.pipeline.stage.origin.lib.BasicConfig;
import com.streamsets.pipeline.stage.origin.lib.MessageConfig;

@StageDef(
   version = 4,
   label = "Pulsar Consumer (Legacy)",
   description = "Read data from Pulsar topics",
   icon = "pulsar.png",
   recordsByRef = true,
   upgraderDef = "upgrader/PulsarDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_kzh_cpc_r2b",
   services = {@ServiceDependency(
   service = DataFormatParserService.class,
   configuration = {@ServiceConfiguration(
   name = "displayFormats",
   value = "AVRO,BINARY,DATAGRAM,DELIMITED,JSON,LOG,PROTOBUF,SDC_JSON,TEXT,XML"
)}
)},
   tags = {"Pulsar", "Consumer"}
)
@ConfigGroups(PulsarGroups.class)
@GenerateResourceBundle
public class PulsarDSource extends DSourceOffsetCommitter {
   @ConfigDefBean(
      groups = {"PULSAR"}
   )
   public BasicConfig basicConfig;
   @ConfigDefBean(
      groups = {"PULSAR"}
   )
   public MessageConfig messageConfig;
   @ConfigDefBean
   public PulsarSourceConfig pulsarConfig;

   protected Source createSource() {
      return new PulsarSource(this.basicConfig, this.pulsarConfig, new PulsarMessageConsumerFactoryImpl(), new PulsarMessageConverterImpl(this.messageConfig));
   }
}
