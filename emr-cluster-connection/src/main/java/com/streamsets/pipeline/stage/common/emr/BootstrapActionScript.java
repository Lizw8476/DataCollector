package com.streamsets.pipeline.stage.common.emr;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class BootstrapActionScript {
   @ConfigDef(
      required = true,
      type = Type.TEXT,
      label = "Scripts",
      description = "Content of a bootstrap action script",
      displayPosition = 2131,
      defaultValue = "",
      lines = 5
   )
   public String script;
}
