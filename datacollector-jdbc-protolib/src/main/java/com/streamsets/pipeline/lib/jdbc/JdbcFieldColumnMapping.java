package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class JdbcFieldColumnMapping {
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Column Name",
      description = "The database column name.",
      displayPosition = 10
   )
   public String columnName;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "SDC Field",
      description = "The field in the record to receive the value.",
      displayPosition = 20
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String field;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Default Value",
      description = "The default value to be used when the database returns no row. If not set, the Missing Values Behavior applies.",
      displayPosition = 30
   )
   public String defaultValue;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.MODEL,
      defaultValue = "USE_COLUMN_TYPE",
      label = "Data Type",
      description = "The field type. By default, the column type from the database will be used. But if the field type is provided, it will overwrite the column type. Note that if the default value is provided, the field type must also be provided.",
      displayPosition = 40
   )
   @ValueChooserModel(DataTypeChooserValues.class)
   public DataType dataType;

   public JdbcFieldColumnMapping(String columnName, String field) {
      this(columnName, field, "", DataType.USE_COLUMN_TYPE);
   }

   public JdbcFieldColumnMapping(String columnName, String field, String defaultValue, DataType dataType) {
      this.columnName = columnName;
      this.field = field;
      this.defaultValue = defaultValue;
      this.dataType = dataType;
   }

   public JdbcFieldColumnMapping() {
   }
}
