package com.streamsets.pipeline.stage.processor.fieldreplacer.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.FieldEL;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;

public class ReplaceRule {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Fields",
      description = "Field(s) that should be replaced.",
      group = "REPLACE",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {FieldEL.class},
      displayPosition = 10
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String fields;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Set to Null",
      description = "Whether the field should be set to NULL or not.",
      group = "REPLACE",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   public boolean setToNull;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "New value",
      description = "Replacement value for the given field(s).",
      group = "REPLACE",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, FieldEL.class, TimeNowEL.class},
      dependencies = {@Dependency(
   configName = "setToNull",
   triggeredByValues = {"false"}
)},
      displayPosition = 30,
      displayMode = DisplayMode.BASIC
   )
   public String replacement;
}
