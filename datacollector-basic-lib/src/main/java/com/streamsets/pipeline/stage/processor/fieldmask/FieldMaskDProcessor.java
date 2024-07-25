package com.streamsets.pipeline.stage.processor.fieldmask;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageBehaviorFlags;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import java.util.List;

@StageDef(
   version = 1,
   label = "Field Masker",
   description = "Masks field values",
   icon = "mask.png",
   flags = {StageBehaviorFlags.PURE_FUNCTION},
   upgraderDef = "upgrader/FieldMaskDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_vgg_z44_wq"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class FieldMaskDProcessor extends DProcessor {
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "",
      label = "",
      description = "",
      displayPosition = 10,
      group = "MASKING"
   )
   @ListBeanModel
   public List fieldMaskConfigs;

   protected Processor createProcessor() {
      return new FieldMaskProcessor(this.fieldMaskConfigs);
   }
}
