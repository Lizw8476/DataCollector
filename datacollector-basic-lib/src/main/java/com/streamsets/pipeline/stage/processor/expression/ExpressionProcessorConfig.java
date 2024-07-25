package com.streamsets.pipeline.stage.processor.expression;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;

public class ExpressionProcessorConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "/",
      label = "Output Field",
      description = "Use an existing field or enter a new field. Using an existing field overwrites the original value.",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "EXPRESSIONS"
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String fieldToSet;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "${record:value('/')}",
      label = "Field Expression",
      description = "Use the expression language to modify values in a field.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      elDefs = {RecordEL.class, ELSupport.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      group = "EXPRESSIONS"
   )
   public String expression;
}
