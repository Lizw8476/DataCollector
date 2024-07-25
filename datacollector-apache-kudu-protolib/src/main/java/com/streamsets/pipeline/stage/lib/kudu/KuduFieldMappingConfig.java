package com.streamsets.pipeline.stage.lib.kudu;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class KuduFieldMappingConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "SDC Field",
      description = "The field in the incoming record",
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
      description = "Corresponding column name in Kudu",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   public String columnName;

   public KuduFieldMappingConfig(String field, String columnName) {
      this.field = field;
      this.columnName = columnName;
   }

   public KuduFieldMappingConfig() {
   }
}
