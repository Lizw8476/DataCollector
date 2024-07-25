package com.streamsets.pipeline.stage.origin.mongodb.atlas;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class MongoDBAtlasSourceConfigBean extends MongoDBAtlasAbstractSourceConfigBean {
   @ConfigDef(
      required = false,
      type = Type.TEXT,
      label = "Custom Filter",
      description = "Optional custom filter applied to the find operation on the collection",
      displayPosition = 999,
      displayMode = DisplayMode.BASIC,
      group = "MONGODB_ATLAS",
      mode = Mode.JSON
   )
   public String userFilter;
}
