package com.streamsets.pipeline.lib.parser.log;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class RegExConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "/",
      label = "Field Path",
      description = "",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC
   )
   public String fieldPath;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1",
      label = "Regular Expression Group",
      description = "",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   public int group;
}
