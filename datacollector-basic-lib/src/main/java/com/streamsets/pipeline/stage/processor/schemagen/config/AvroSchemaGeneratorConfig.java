package com.streamsets.pipeline.stage.processor.schemagen.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.util.ArrayList;
import java.util.List;

public class AvroSchemaGeneratorConfig extends SpecificSchemaGeneratorConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "avroSchema",
      label = "Header Attribute",
      description = "Name of the header attribute where the generated schema will be stored.",
      group = "SCHEMA",
      displayPosition = 11,
      displayMode = DisplayMode.BASIC
   )
   public String attributeName = "avroSchema";
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "[]",
      label = "Default Values for Types",
      description = "Enables to configure different default value for each type.",
      group = "#0",
      dependencies = {@Dependency(
   configName = "avroNullableFields",
   triggeredByValues = {"false"}
)},
      displayPosition = 40,
      displayMode = DisplayMode.ADVANCED
   )
   @ListBeanModel
   public List avroDefaultTypes = new ArrayList();
}
