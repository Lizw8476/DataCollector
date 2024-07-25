package com.streamsets.pipeline.stage.processor.generator;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class DataGeneratorConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "/",
      label = "Target field",
      description = "Name of the output field for serialized record.",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "GENERATOR"
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String targetField;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "BYTE_ARRAY",
      label = "Output Type",
      description = "Output data type",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "GENERATOR"
   )
   @ValueChooserModel(OutputTypeChooserType.class)
   public OutputType outputType;
}
