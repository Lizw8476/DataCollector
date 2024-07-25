package com.streamsets.datacollector.creation;

import com.google.common.collect.ImmutableSet;
import com.streamsets.datacollector.config.OnRecordErrorChooserValues;
import com.streamsets.datacollector.el.RuntimeEL;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.OnRecordError;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import java.util.List;
import java.util.Set;

@GenerateResourceBundle
public class StageConfigBean {
   public static final String STAGE_ON_RECORD_ERROR_CONFIG = "stageOnRecordError";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "TO_ERROR",
      label = "On Record Error",
      description = "Action to take with records sent to error",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      group = ""
   )
   @ValueChooserModel(OnRecordErrorChooserValues.class)
   public OnRecordError stageOnRecordError;
   public static final String STAGE_REQUIRED_FIELDS_CONFIG = "stageRequiredFields";
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "",
      label = "Required Fields",
      description = "Records without any of these fields are sent to error",
      displayPosition = 10,
      displayMode = DisplayMode.ADVANCED,
      group = ""
   )
   @FieldSelectorModel
   public List<String> stageRequiredFields;
   public static final String STAGE_PRECONDITIONS_CONFIG = "stageRecordPreconditions";
   @ConfigDef(
      required = false,
      type = Type.LIST,
      defaultValue = "[]",
      label = "Preconditions",
      description = "Records that don't satisfy all the preconditions are sent to error",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED,
      group = "",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, RuntimeEL.class}
   )
   public List<String> stageRecordPreconditions;
   public static final Set CONFIGS = ImmutableSet.of("stageOnRecordError", "stageRecordPreconditions", "stageRequiredFields");
}
