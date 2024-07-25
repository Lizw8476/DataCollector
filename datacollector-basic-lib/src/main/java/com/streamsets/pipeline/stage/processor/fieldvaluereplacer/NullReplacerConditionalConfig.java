package com.streamsets.pipeline.stage.processor.fieldvaluereplacer;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import java.util.List;

public class NullReplacerConditionalConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "Fields",
      group = "REPLACE",
      description = "Specify fields to null",
      displayPosition = 10
   )
   @FieldSelectorModel
   public List fieldsToNull;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Condition",
      group = "REPLACE",
      description = "Condition for replacing the fields with null. Leave empty to replace all the configured fields with null",
      displayPosition = 20,
      elDefs = {RecordEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String condition;
}
