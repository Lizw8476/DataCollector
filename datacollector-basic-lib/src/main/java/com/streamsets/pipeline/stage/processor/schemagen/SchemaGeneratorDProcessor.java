package com.streamsets.pipeline.stage.processor.schemagen;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageBehaviorFlags;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import com.streamsets.pipeline.stage.processor.schemagen.config.Groups;
import com.streamsets.pipeline.stage.processor.schemagen.config.SchemaGeneratorConfig;

@StageDef(
   version = 2,
   label = "Schema Generator",
   description = "Generate schema based on incoming records.",
   icon = "schemagen.png",
   flags = {StageBehaviorFlags.PURE_FUNCTION},
   upgraderDef = "upgrader/SchemaGeneratorDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_szj_ms3_x1b"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class SchemaGeneratorDProcessor extends DProcessor {
   @ConfigDefBean
   public SchemaGeneratorConfig config;

   protected Processor createProcessor() {
      return new SchemaGeneratorProcessor(this.config);
   }
}
