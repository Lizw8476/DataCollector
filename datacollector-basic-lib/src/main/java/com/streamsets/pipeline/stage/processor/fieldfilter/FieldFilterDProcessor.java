package com.streamsets.pipeline.stage.processor.fieldfilter;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageBehaviorFlags;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import com.streamsets.pipeline.lib.el.FieldEL;
import com.streamsets.pipeline.lib.el.RecordEL;
import java.util.List;

@StageDef(
   version = 1,
   label = "Field Remover",
   description = "Removes fields from a record",
   icon = "filter.png",
   upgraderDef = "upgrader/FieldFilterDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_c1j_btr_wq",
   flags = {StageBehaviorFlags.PURE_FUNCTION},
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EDGE, ExecutionMode.EMR_BATCH}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class FieldFilterDProcessor extends DProcessor {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "REMOVE",
      label = "Action",
      description = "",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "FILTER"
   )
   @ValueChooserModel(FilterOperationChooserValues.class)
   public FilterOperation filterOperation;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "Fields",
      description = "",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "FILTER",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, FieldEL.class}
   )
   @FieldSelectorModel
   public List fields;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Constant",
      description = "",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "FILTER",
      dependsOn = "filterOperation",
      triggeredByValue = {"REMOVE_CONSTANT"}
   )
   public String constant;

   protected Processor createProcessor() {
      return new FieldFilterProcessor(this.filterOperation, this.fields, this.constant);
   }
}
