package com.streamsets.pipeline.stage.origin.kinesis;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.util.HashMap;
import java.util.Map;

public class LeaseTableConfig {
   @ConfigDef(
      required = false,
      type = Type.MAP,
      label = "Tags",
      description = "Tags to apply to the lease table in DynamoDB",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public Map tags = new HashMap();
}
