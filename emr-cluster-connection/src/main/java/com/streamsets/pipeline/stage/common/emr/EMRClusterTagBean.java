package com.streamsets.pipeline.stage.common.emr;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class EMRClusterTagBean {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Tag Name",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC
   )
   public String tag;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Tag Value",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   public String value;
}
