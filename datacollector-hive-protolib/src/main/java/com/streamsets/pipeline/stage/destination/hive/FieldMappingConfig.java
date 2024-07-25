package com.streamsets.pipeline.stage.destination.hive;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class FieldMappingConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "SDC Field",
      description = "The field in the incoming record to output.",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String field;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Column Name",
      description = "The column name to write this field to.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   public String columnName;

   public FieldMappingConfig(String field, String columnName) {
      this.field = field;
      this.columnName = columnName;
   }

   public FieldMappingConfig() {
   }
}
