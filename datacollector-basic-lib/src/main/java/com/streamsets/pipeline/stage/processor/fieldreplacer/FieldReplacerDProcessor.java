package com.streamsets.pipeline.stage.processor.fieldreplacer;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageBehaviorFlags;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import com.streamsets.pipeline.stage.processor.fieldreplacer.config.ReplacerConfigBean;

@StageDef(
   version = 2,
   label = "Field Replacer",
   description = "Replaces field values.",
   icon = "replacer.png",
   flags = {StageBehaviorFlags.PURE_FUNCTION},
   upgraderDef = "upgrader/FieldReplacerDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_fk5_kd3_4cb"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class FieldReplacerDProcessor extends DProcessor {
   @ConfigDefBean
   public ReplacerConfigBean conf;

   protected Processor createProcessor() {
      return new FieldReplacerProcessor(this.conf);
   }
}
