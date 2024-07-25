package com.streamsets.pipeline.stage.origin.jdbc.cdc.sqlserver;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class CDCTableConfigBean {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Capture Instance Name",
      description = "If capture instance is not specified when enabling CDC tables, the default value for Capture Instance Name is <schema>_<table>",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      defaultValue = "dbo_%",
      group = "TABLE"
   )
   public String capture_instance;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Table Exclusion Pattern",
      description = "Pattern of the table names to exclude from being read. Use a Java regex syntax. Leave empty if no exclusion needed.",
      displayPosition = 40,
      displayMode = DisplayMode.ADVANCED,
      group = "TABLE"
   )
   public String tableExclusionPattern;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Initial Offset",
      description = "Use the last-saved offset or leave it empty to process all data",
      displayPosition = 50,
      displayMode = DisplayMode.ADVANCED,
      group = "TABLE"
   )
   public String initialOffset;
}
