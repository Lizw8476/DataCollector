package com.streamsets.pipeline.stage.processor.fieldtypeconverter;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.PrimitiveFieldTypeChooserValues;

public class WholeTypeConverterConfig extends BaseConverterConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "INTEGER",
      label = "Source type",
      description = "Converts all fields of given type",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "TYPE_CONVERSION"
   )
   @ValueChooserModel(PrimitiveFieldTypeChooserValues.class)
   public Field.Type sourceType;
}
