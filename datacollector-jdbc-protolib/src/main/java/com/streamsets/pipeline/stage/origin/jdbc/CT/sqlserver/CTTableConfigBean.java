package com.streamsets.pipeline.stage.origin.jdbc.CT.sqlserver;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class CTTableConfigBean {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Schema",
      description = "Schema Name",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      defaultValue = "dbo",
      group = "TABLE"
   )
   public String schema;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Table Name Pattern",
      description = "Pattern of the table names to read. Use a SQL like syntax.",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      defaultValue = "%",
      group = "TABLE"
   )
   public String tablePattern;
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
      type = Type.NUMBER,
      label = "Initial Offset",
      description = "Use -1 to opt out of this option",
      displayPosition = 50,
      displayMode = DisplayMode.ADVANCED,
      defaultValue = "-1",
      group = "TABLE"
   )
   public long initialOffset = -1L;
}
