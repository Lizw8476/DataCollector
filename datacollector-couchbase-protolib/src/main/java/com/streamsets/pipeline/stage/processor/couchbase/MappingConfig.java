package com.streamsets.pipeline.stage.processor.couchbase;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class MappingConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Sub-Document Path",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      description = "The document property name",
      group = "SUBDOC"
   )
   public String property;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Output Field",
      description = "Record field for the lookup data",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "SUBDOC"
   )
   public String sdcField;
}
