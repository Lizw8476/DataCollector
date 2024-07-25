package com.streamsets.pipeline.stage.processor.jsonparser;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;

@StageDef(
   version = 1,
   label = "JSON Parser",
   description = "Parses a string field with JSON data",
   icon = "json.png",
   upgraderDef = "upgrader/JsonParserDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_kwz_lg2_zq"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class JsonParserDProcessor extends DProcessor {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "Field to Parse",
      description = "String field that contains a JSON object",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "JSON"
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String fieldPathToParse;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Ignore Control Characters",
      description = "Use only if required as it impacts reading performance",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "JSON"
   )
   public boolean removeCtrlChars;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Target Field",
      description = "Name of the field to set the parsed JSON data to",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "JSON"
   )
   public String parsedFieldPath;

   protected Processor createProcessor() {
      return new JsonParserProcessor(this.fieldPathToParse, this.removeCtrlChars, this.parsedFieldPath);
   }
}
