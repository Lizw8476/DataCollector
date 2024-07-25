package com.streamsets.pipeline.lib.googlecloud;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class ClusterLabel {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Label",
      description = "Label key",
      displayPosition = 181,
      defaultValue = ""
   )
   public String key;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      description = "Label value",
      label = "Value",
      displayPosition = 182,
      defaultValue = ""
   )
   public String value;
}
