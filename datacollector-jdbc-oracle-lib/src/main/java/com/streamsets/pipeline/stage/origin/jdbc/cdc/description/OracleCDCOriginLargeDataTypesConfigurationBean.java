package com.streamsets.pipeline.stage.origin.jdbc.cdc.description;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.LargeDataTypesValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.LargeDataTypesValuesChooser;

public class OracleCDCOriginLargeDataTypesConfigurationBean {
   @ConfigDef(
      defaultValue = "BLOB",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1000,
      group = "#0",
      label = "Data Type",
      description = "Name of the data type.",
      required = true,
      type = Type.MODEL
   )
   @ValueChooserModel(LargeDataTypesValuesChooser.class)
   public LargeDataTypesValues dataType;
   @ConfigDef(
      defaultValue = "-1",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1010,
      group = "#0",
      label = "Max Size",
      description = "Maximum size in bytes (BLOB) or characters (CLOB). Use -1 to set no maximum size.",
      max = 2147483647L,
      min = -1L,
      required = true,
      type = Type.NUMBER
   )
   public int maxSize;
}
