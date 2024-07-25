package com.streamsets.stage.config.data.fileformat;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.stage.config.utils.DestinationAvroSchemaSource;
import com.streamsets.stage.config.utils.DestinationAvroSchemaSourceChooserValues;
import java.util.ArrayList;
import java.util.List;

public class AvroFileFormatConfig implements FileFormatConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Avro Schema Location",
      description = "Location of the Avro schema to use",
      displayPosition = 6,
      defaultValue = "INFER",
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   @ValueChooserModel(DestinationAvroSchemaSourceChooserValues.class)
   public DestinationAvroSchemaSource avroSchemaSource;
   @ConfigDef(
      required = true,
      type = Type.TEXT,
      label = "Avro Schema",
      description = "Overrides the schema included in the data (if any). Optionally use the runtime:loadResource function to use a schema stored in a file.",
      displayPosition = 7,
      group = "#0",
      dependencies = {@Dependency(
   configName = "avroSchemaSource",
   triggeredByValues = {"INLINE"}
)},
      mode = Mode.JSON
   )
   public String avroSchema;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Nullable fields",
      description = "If set to true all schema fields will be created as unions allowing null values",
      group = "#0",
      dependencies = {@Dependency(
   configName = "avroSchemaSource",
   triggeredByValues = {"INFER"}
)},
      displayPosition = 7,
      displayMode = DisplayMode.BASIC
   )
   public boolean isAvroNullableFieldsConfig = false;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Default to Nullable",
      description = "Set default values to Null",
      group = "#0",
      dependencies = {@Dependency(
   configName = "isAvroNullableFieldsConfig",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "avroSchemaSource",
   triggeredByValues = {"INFER"}
)},
      displayPosition = 8,
      displayMode = DisplayMode.BASIC
   )
   public boolean isAvroDefaultNullableConfig;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "[]",
      label = "Default Values for Types",
      description = "Enables to configure different default value for each type",
      group = "#0",
      dependencies = {@Dependency(
   configName = "avroSchemaSource",
   triggeredByValues = {"INFER"}
), @Dependency(
   configName = "isAvroNullableFieldsConfig",
   triggeredByValues = {"false"}
)},
      displayPosition = 9
   )
   @ListBeanModel
   public List avroDefaultTypes = new ArrayList();
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Expand Types",
      description = "For SDC types that Avro does not have direct equivalent, expand them to the closest 'bigger' equivalent",
      group = "#0",
      dependencies = {@Dependency(
   configName = "avroSchemaSource",
   triggeredByValues = {"INFER"}
)},
      displayPosition = 10
   )
   public boolean avroExpandTypes;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "precision",
      label = "Precision Field Attribute",
      description = "Name of the field attribute that stores precision for decimal fields",
      group = "#0",
      dependencies = {@Dependency(
   configName = "avroSchemaSource",
   triggeredByValues = {"INFER"}
)},
      displayPosition = 11
   )
   public String precisionAttribute = "precision";
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "scale",
      label = "Scale Field Attribute",
      description = "Name of the field attribute that stores scale for decimal fields",
      group = "#0",
      displayPosition = 12,
      dependencies = {@Dependency(
   configName = "avroSchemaSource",
   triggeredByValues = {"INFER"}
)}
   )
   public String scaleAttribute = "scale";
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "-1",
      label = "Default Precision",
      description = "Default precision when given field attribute does not exists or is invalid. Use -1 to disable default value",
      group = "#0",
      displayPosition = 13,
      dependencies = {@Dependency(
   configName = "avroSchemaSource",
   triggeredByValues = {"INFER"}
)}
   )
   public int defaultPrecision;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      label = "Default Scale",
      defaultValue = "-1",
      description = "Default scale when given field attribute does not exists or is invalid. Use -1 to disable default value",
      group = "#0",
      displayPosition = 14,
      dependencies = {@Dependency(
   configName = "avroSchemaSource",
   triggeredByValues = {"INFER"}
)}
   )
   public int defaultScale;

   public DestinationAvroSchemaSource getAvroSchemaSource() {
      return this.avroSchemaSource;
   }

   public String getAvroSchema() {
      return this.avroSchema;
   }

   public boolean isAvroNullableFieldsConfig() {
      return this.isAvroNullableFieldsConfig;
   }

   public boolean isAvroDefaultNullableConfig() {
      return this.isAvroDefaultNullableConfig;
   }

   public List getAvroDefaultTypes() {
      return this.avroDefaultTypes;
   }

   public boolean isAvroExpandTypes() {
      return this.avroExpandTypes;
   }

   public String getScaleAttribute() {
      return this.scaleAttribute;
   }

   public int getDefaultPrecision() {
      return this.defaultPrecision;
   }

   public int getDefaultScale() {
      return this.defaultScale;
   }

   public String getPrecisionAttribute() {
      return this.precisionAttribute;
   }
}
