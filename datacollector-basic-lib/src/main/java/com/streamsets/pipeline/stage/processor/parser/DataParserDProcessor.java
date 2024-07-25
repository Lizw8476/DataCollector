package com.streamsets.pipeline.stage.processor.parser;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import com.streamsets.pipeline.api.service.ServiceConfiguration;
import com.streamsets.pipeline.api.service.ServiceDependency;
import com.streamsets.pipeline.api.service.dataformats.DataFormatParserService;

@StageDef(
   version = 2,
   label = "Data Parser",
   description = "Parses a field with data",
   icon = "coding.png",
   services = {@ServiceDependency(
   service = DataFormatParserService.class,
   configuration = {@ServiceConfiguration(
   name = "displayFormats",
   value = "AVRO,DELIMITED,JSON,LOG,NETFLOW,PROTOBUF,SYSLOG,SDC_JSON,XML"
)}
)},
   upgrader = DataParserUpgrader.class,
   upgraderDef = "upgrader/DataParserDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_cx3_2yk_r1b"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class DataParserDProcessor extends DProcessor {
   @ConfigDefBean
   public DataParserConfig configs;

   protected Processor createProcessor() {
      return new DataParserProcessor(this.configs);
   }
}
