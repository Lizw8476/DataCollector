package com.streamsets.pipeline.lib.connection.couchbase;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class EnvConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Property Name",
      description = "Name of the CouchbaseEnvironment property to set",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "ENVIRONMENT"
   )
   public String name;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Value",
      description = "CouchbaseEnvironment property value",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "ENVIRONMENT"
   )
   public String value;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Value Type",
      description = "Data type of the property value",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "ENVIRONMENT"
   )
   @ValueChooserModel(EnvDataTypeChooserValues.class)
   public EnvDataType type;
}
