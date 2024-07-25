package com.streamsets.pipeline.stage.processor.logparser;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import com.streamsets.pipeline.api.service.ServiceDependency;
import com.streamsets.pipeline.api.service.dataformats.log.LogParserService;

@StageDef(
   version = 2,
   label = "Log Parser",
   description = "Parses a string field which contains a Log line",
   icon = "logparser.png",
   onlineHelpRefUrl = "index.html?contextID=task_jm1_b4w_fs",
   upgrader = LogParserUpgrader.class,
   upgraderDef = "upgrader/LogParserDProcessor.yaml",
   services = {@ServiceDependency(
   service = LogParserService.class
)}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class LogParserDProcessor extends DProcessor {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "/text",
      label = "Field to Parse",
      description = "String field that contains a LOG line",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "LOG"
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String fieldPathToParse;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "/",
      label = "New Parsed Field",
      description = "Name of the new field to set the parsed JSON data",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "LOG"
   )
   public String parsedFieldPath;

   protected Processor createProcessor() {
      return new LogParserProcessor(this.fieldPathToParse, this.parsedFieldPath);
   }
}
