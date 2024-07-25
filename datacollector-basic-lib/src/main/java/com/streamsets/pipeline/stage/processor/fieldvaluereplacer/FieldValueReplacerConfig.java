package com.streamsets.pipeline.stage.processor.fieldvaluereplacer;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.FieldEL;
import com.streamsets.pipeline.lib.el.RecordEL;
import java.util.List;

public class FieldValueReplacerConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "Fields to Replace",
      description = "You can enter multiple fields to replace with the same value",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, FieldEL.class},
      group = "REPLACE"
   )
   @FieldSelectorModel
   public List fields;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Replacement Value",
      description = "Value to replace nulls",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "REPLACE"
   )
   public String newValue;
}
