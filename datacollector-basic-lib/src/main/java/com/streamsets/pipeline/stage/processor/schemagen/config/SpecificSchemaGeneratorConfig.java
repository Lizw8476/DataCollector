package com.streamsets.pipeline.stage.processor.schemagen.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class SpecificSchemaGeneratorConfig {
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Namespace",
      description = "Namespace for generated schema.",
      group = "#0",
      displayPosition = 15,
      displayMode = DisplayMode.BASIC
   )
   public String avroNamespace;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Doc",
      description = "Documentation string that will be stored in the generated schema.",
      group = "#0",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED
   )
   public String avroDoc;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Nullable fields",
      description = "If set to true all schema fields will be created as unions allowing null values.",
      group = "#0",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC
   )
   public boolean avroNullableFields = false;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Default to Nullable",
      description = "Set default values to Null.",
      group = "#0",
      dependencies = {@Dependency(
   configName = "avroNullableFields",
   triggeredByValues = {"true"}
)},
      displayPosition = 31,
      displayMode = DisplayMode.BASIC
   )
   public boolean avroDefaultNullable;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Expand Types",
      description = "For SDC types that Avro does not have direct equivalent, expand them to the closest 'bigger' equivalent.",
      group = "#0",
      displayPosition = 50,
      displayMode = DisplayMode.ADVANCED
   )
   public boolean avroExpandTypes;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "precision",
      label = "Precision Field Attribute",
      description = "Name of the field attribute that stores precision for decimal fields.",
      group = "TYPES",
      displayPosition = 10,
      displayMode = DisplayMode.ADVANCED
   )
   public String precisionAttribute = "precision";
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "scale",
      label = "Scale Field Attribute",
      description = "Name of the field attribute that stores scale for decimal fields.",
      group = "TYPES",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED
   )
   public String scaleAttribute = "scale";
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "-1",
      label = "Default Precision",
      description = "Default precision when given field attribute does not exists or is invalid. Use -1 to disable default value.",
      group = "TYPES",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED
   )
   public int defaultPrecision;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      label = "Default Scale",
      defaultValue = "-1",
      description = "Default scale when given field attribute does not exists or is invalid. Use -1 to disable default value.",
      group = "TYPES",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED
   )
   public int defaultScale;
}
