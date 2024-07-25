package com.streamsets.pipeline.stage.processor.fieldhasher;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageBehaviorFlags;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import com.streamsets.pipeline.config.OnStagePreConditionFailure;
import com.streamsets.pipeline.config.OnStagePreConditionFailureChooserValues;

@StageDef(
   version = 4,
   label = "Field Hasher",
   description = "Uses an algorithm to hash field values",
   icon = "hash.png",
   upgrader = FieldHasherProcessorUpgrader.class,
   upgraderDef = "upgrader/FieldHasherDProcessor.yaml",
   flags = {StageBehaviorFlags.PURE_FUNCTION},
   onlineHelpRefUrl = "index.html?contextID=task_xjd_dlk_wq"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class FieldHasherDProcessor extends DProcessor {
   @ConfigDefBean(
      groups = {"FIELD_HASHING", "RECORD_HASHING"}
   )
   public HasherConfig hasherConfig;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "TO_ERROR",
      label = "On Field Issue",
      description = "Action for data that does not contain the specified fields, the field value is null or if the field type is Map or List",
      displayPosition = 20,
      group = "FIELD_HASHING"
   )
   @ValueChooserModel(OnStagePreConditionFailureChooserValues.class)
   public OnStagePreConditionFailure onStagePreConditionFailure;

   protected Processor createProcessor() {
      return new FieldHasherProcessor(this.hasherConfig, this.onStagePreConditionFailure);
   }
}
