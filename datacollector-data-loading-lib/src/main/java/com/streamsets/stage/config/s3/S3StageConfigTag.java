package com.streamsets.stage.config.s3;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class S3StageConfigTag {
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      defaultValue = "",
      type = Type.STRING,
      label = "Key",
      description = "Unique tag key",
      displayPosition = 0,
      group = "#0"
   )
   public String key;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      defaultValue = "",
      type = Type.STRING,
      label = "Value",
      displayPosition = 10,
      group = "#0"
   )
   public String value;
}
