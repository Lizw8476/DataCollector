package com.streamsets.pipeline.stage.processor.schemagen.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class ParquetSchemaGeneratorConfig extends SpecificSchemaGeneratorConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "parquetSchema",
      label = "Header Attribute",
      description = "Name of the header attribute where the generated schema will be stored.",
      group = "SCHEMA",
      displayPosition = 11,
      displayMode = DisplayMode.BASIC
   )
   public String attributeName = "parquetSchema";
}
