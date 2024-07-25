package com.streamsets.pipeline.stage.processor.fieldmerger;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class FieldMergerConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "From Field",
      description = "The field in the incoming record to merge.",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "MERGE"
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String fromField;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "To Field",
      description = "The field to merge into.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "MERGE"
   )
   public String toField;
}
