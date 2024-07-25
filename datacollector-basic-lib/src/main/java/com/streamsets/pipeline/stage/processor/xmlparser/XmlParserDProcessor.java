package com.streamsets.pipeline.stage.processor.xmlparser;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;

@StageDef(
   version = 1,
   label = "XML Parser",
   description = "Parses a string field with XML data",
   icon = "xmlparser.png",
   upgraderDef = "upgrader/XmlParserDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_txd_55q_k5"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class XmlParserDProcessor extends DProcessor {
   @ConfigDefBean
   public XmlParserConfig configs;

   protected Processor createProcessor() {
      return new XmlParserProcessor(this.configs);
   }
}
