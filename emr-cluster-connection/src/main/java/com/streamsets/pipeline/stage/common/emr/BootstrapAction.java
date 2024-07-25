package com.streamsets.pipeline.stage.common.emr;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class BootstrapAction {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Location",
      description = "S3 URI where the action script is located",
      displayPosition = 2121,
      defaultValue = ""
   )
   public String location;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      description = "Arguments of the action script",
      label = "Arguments",
      displayPosition = 2122,
      defaultValue = ""
   )
   public String arguments;
}
