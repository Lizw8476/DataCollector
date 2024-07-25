package com.streamsets.pipeline.stage.processor.fieldflattener;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageBehaviorFlags;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;

@StageDef(
   version = 2,
   label = "Field Flattener",
   description = "Flattens nested structures.",
   icon = "flattener.png",
   flags = {StageBehaviorFlags.PURE_FUNCTION},
   upgraderDef = "upgrader/FieldFlattenerDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_xdv_kkk_fx"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class FieldFlattenerDProcessor extends DProcessor {
   @ConfigDefBean
   public FieldFlattenerConfig config;

   protected Processor createProcessor() {
      return new FieldFlattenerProcessor(this.config);
   }
}
