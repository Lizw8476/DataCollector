package com.streamsets.pipeline.stage.processor.jsongenerator;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageBehaviorFlags;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;

@StageDef(
   version = 1,
   label = "JSON Generator",
   description = "Serializes a field to a string field in JSON format",
   icon = "json.png",
   flags = {StageBehaviorFlags.PURE_FUNCTION},
   upgraderDef = "upgrader/JsonGeneratorDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_kgk_3w1_h1b"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class JsonGeneratorDProcessor extends DProcessor {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Field to Serialize",
      description = "Map or List field to serialize to JSON",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "JSON"
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String fieldPathToSerialize;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Target Field",
      description = "Name of the field in which to place the serialized JSON string",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "JSON"
   )
   public String outputFieldPath;

   protected Processor createProcessor() {
      return new JsonGeneratorProcessor(this.fieldPathToSerialize, this.outputFieldPath);
   }
}
