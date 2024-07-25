package com.streamsets.pipeline.stage.processor.mleap;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class InputConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "MLeap Input Field",
      description = "MLeap Input Field",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC
   )
   public String pmmlFieldName;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "Field to Convert",
      description = "Field in the record to convert to MLeap Input Field",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String fieldName;
}
