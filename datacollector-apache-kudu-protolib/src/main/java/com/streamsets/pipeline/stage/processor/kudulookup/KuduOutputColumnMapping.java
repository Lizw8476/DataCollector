package com.streamsets.pipeline.stage.processor.kudulookup;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class KuduOutputColumnMapping {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Column Name",
      description = "Column name in Kudu table",
      displayPosition = 10
   )
   public String columnName;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "SDC Field",
      description = "Field to write in outgoing record",
      displayPosition = 20,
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
      label = "Default Value",
      description = "Default value to use if no value found in Kudu",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC
   )
   public String defaultValue;

   public KuduOutputColumnMapping() {
   }

   public KuduOutputColumnMapping(String columnName, String fieldName, String defaultValue) {
      this.columnName = columnName;
      this.field = fieldName;
      this.defaultValue = defaultValue;
   }
}
