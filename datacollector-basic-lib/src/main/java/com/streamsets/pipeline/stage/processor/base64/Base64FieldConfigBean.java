package com.streamsets.pipeline.stage.processor.base64;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class Base64FieldConfigBean {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Origin Field Path",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "BASE64"
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String originFieldPath;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Result Field Path",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "BASE64"
   )
   public String resultFieldPath;
}
