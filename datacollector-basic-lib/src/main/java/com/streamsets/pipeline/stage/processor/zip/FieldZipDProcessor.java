package com.streamsets.pipeline.stage.processor.zip;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageBehaviorFlags;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;

@StageDef(
   version = 1,
   label = "Field Zip",
   description = "Zips two lists together into one.",
   icon = "zipper.png",
   upgrader = FieldZipProcessorUpgrader.class,
   upgraderDef = "upgrader/FieldZipDProcessor.yaml",
   flags = {StageBehaviorFlags.PURE_FUNCTION},
   onlineHelpRefUrl = "index.html?contextID=task_nqj_51k_yx"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class FieldZipDProcessor extends DProcessor {
   @ConfigDefBean
   public FieldZipConfigBean fieldZipConfigBean;

   protected Processor createProcessor() {
      return new FieldZipProcessor(this.fieldZipConfigBean);
   }
}
