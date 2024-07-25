package com.streamsets.pipeline.stage.origin.couchbase;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.couchbase.CouchbaseLocationConfig;
import java.util.List;

public class CouchbaseLocationSelectConfig extends CouchbaseLocationConfig {
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.LIST,
      label = "Where",
      description = "Each condition will be a logical AND added to the SELECT query used to retrieve documents. Metadata fields can be accessed using META(), and document fields can be accessed using DOCUMENT.",
      defaultValue = "[]",
      displayPosition = 30,
      group = "#0"
   )
   public List where;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      label = "Order By",
      description = "Order used to retrieve documents and maintain the offset. Metadata fields can be accessed using META(), and document fields can be accessed using DOCUMENT.",
      defaultValue = "META().id",
      displayPosition = 35,
      group = "#0"
   )
   public String order;
}
