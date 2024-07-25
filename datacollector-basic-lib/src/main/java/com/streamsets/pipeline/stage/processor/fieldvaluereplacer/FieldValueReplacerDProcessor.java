package com.streamsets.pipeline.stage.processor.fieldvaluereplacer;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageBehaviorFlags;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import com.streamsets.pipeline.config.OnStagePreConditionFailure;
import com.streamsets.pipeline.config.OnStagePreConditionFailureChooserValues;
import java.util.List;

/** @deprecated */
@StageDef(
   version = 3,
   label = "Value Replacer",
   description = "Replaces null values with a constant and replaces values with NULL",
   icon = "replacer.png",
   beta = true,
   onlineHelpRefUrl = "index.html?contextID=task_ihq_ymf_zq",
   flags = {StageBehaviorFlags.PURE_FUNCTION},
   upgrader = FieldValueReplacerUpgrader.class,
   upgraderDef = "upgrader/FieldValueReplacerDProcessor.yaml"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
@Deprecated
public class FieldValueReplacerDProcessor extends DProcessor {
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "",
      label = "Fields to Null",
      description = "Conditionally Replaces existing values with null values",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "REPLACE"
   )
   @ListBeanModel
   public List nullReplacerConditionalConfigs;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "",
      label = "Replace Null Values",
      description = "Replaces the null values in a field with a specified value.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "REPLACE"
   )
   @ListBeanModel
   public List fieldsToReplaceIfNull;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "TO_ERROR",
      label = "Field Does Not Exist",
      description = "Action for data that does not contain the specified fields",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "REPLACE"
   )
   @ValueChooserModel(OnStagePreConditionFailureChooserValues.class)
   public OnStagePreConditionFailure onStagePreConditionFailure;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "",
      label = "Conditionally Replace Values",
      description = "Conditionally replaces values with new specified value.",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "REPLACE"
   )
   @ListBeanModel
   public List fieldsToConditionallyReplace;

   protected Processor createProcessor() {
      return new FieldValueReplacerProcessor(this.nullReplacerConditionalConfigs, this.fieldsToReplaceIfNull, this.fieldsToConditionallyReplace, this.onStagePreConditionFailure);
   }
}
