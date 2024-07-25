package com.streamsets.pipeline.stage.processor.fieldrenamer;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class FieldRenamerConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Source Field Expression",
      description = "Existing fields to rename. You can use regular expressions to rename a set of fields.",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "RENAME"
   )
   public String fromFieldExpression;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Target Field Expression",
      description = "New name for the field. You can use regular expressions to rename a set of fields.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      evaluation = Evaluation.EXPLICIT,
      group = "RENAME"
   )
   public String toFieldExpression;
}
