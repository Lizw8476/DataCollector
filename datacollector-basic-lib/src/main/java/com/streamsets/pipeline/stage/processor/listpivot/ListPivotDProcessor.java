package com.streamsets.pipeline.stage.processor.listpivot;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import com.streamsets.pipeline.config.OnStagePreConditionFailure;
import com.streamsets.pipeline.config.OnStagePreConditionFailureChooserValues;

@StageDef(
   version = 3,
   label = "Field Pivoter",
   description = "Produce new records for each element of a list or map field",
   icon = "pivoter.png",
   upgrader = ListPivotProcessorUpgrader.class,
   upgraderDef = "upgrader/ListPivotDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_dn1_k13_qw"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class ListPivotDProcessor extends DProcessor {
   @ConfigDef(
      required = true,
      group = "PIVOT",
      type = Type.MODEL,
      defaultValue = "",
      label = "Field To Pivot",
      description = "Path to the field that will be exploded into multiple records (supported types are LIST and LIST_MAP).",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String listPath;
   @ConfigDef(
      required = true,
      group = "PIVOT",
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Copy All Fields",
      description = "Copy all non-pivot fields to each resulting record. If this is not set, then the pivoted value is set as the root field of the record.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   public boolean copyFields;
   @ConfigDef(
      required = false,
      group = "PIVOT",
      type = Type.STRING,
      defaultValue = "",
      dependsOn = "copyFields",
      triggeredByValue = {"true"},
      label = "Pivoted Items Path",
      description = "Path in the new record where the pivoted list items are written to. Each record will contain oneitem from the original list at this path. If this is not specified, the path of the original list is used. If there is data at this field path, it will be overwritten.",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC
   )
   public String newPath;
   @ConfigDef(
      required = true,
      group = "PIVOT",
      type = Type.BOOLEAN,
      dependsOn = "newPath",
      triggeredByValue = {"true"},
      defaultValue = "true",
      label = "Remove Pivot Field",
      description = "If this is set, old pivot field values will not be copied to new record.",
      displayPosition = 31,
      displayMode = DisplayMode.BASIC
   )
   public boolean replaceListField;
   @ConfigDef(
      required = true,
      group = "PIVOT",
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Save Original Field Name",
      description = "Specifies whether or not to save the original field name of the pivoted field.",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC
   )
   public boolean saveOriginalFieldName;
   @ConfigDef(
      required = true,
      group = "PIVOT",
      type = Type.STRING,
      defaultValue = "",
      dependsOn = "saveOriginalFieldName",
      triggeredByValue = {"true"},
      label = "Original Field Name Path",
      description = "Path in the new record to store the name of the field that was pivoted.",
      displayPosition = 41,
      displayMode = DisplayMode.BASIC
   )
   public String originalFieldNamePath;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "TO_ERROR",
      label = "Field Does Not Exist",
      description = "Action for data that does not contain the specified fields",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "PIVOT"
   )
   @ValueChooserModel(OnStagePreConditionFailureChooserValues.class)
   public OnStagePreConditionFailure onStagePreConditionFailure;

   protected Processor createProcessor() {
      return new ListPivotProcessor(this.listPath, this.newPath, this.copyFields, this.replaceListField, this.saveOriginalFieldName, this.originalFieldNamePath, this.onStagePreConditionFailure);
   }
}
