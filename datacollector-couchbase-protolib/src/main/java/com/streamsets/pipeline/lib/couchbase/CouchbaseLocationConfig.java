package com.streamsets.pipeline.lib.couchbase;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class CouchbaseLocationConfig {
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      label = "Bucket",
      displayPosition = 15,
      group = "#0"
   )
   public String bucket;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.STRING,
      label = "Scope",
      defaultValue = "_default",
      displayPosition = 20,
      group = "#0"
   )
   public String scope;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.STRING,
      label = "Collection",
      defaultValue = "_default",
      displayPosition = 25,
      group = "#0"
   )
   public String collection;
}
