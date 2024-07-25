package com.streamsets.pipeline.stage.origin.jdbc.cdc;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class SchemaTableConfigBean {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Schema",
      description = "Schema Name",
      displayPosition = 10,
      group = "#0"
   )
   public String schema;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Table Name Pattern",
      description = "Pattern of the table names to read. Use a SQL like syntax.",
      displayPosition = 20,
      group = "#0"
   )
   public String table;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Exclusion Pattern",
      description = "Pattern of the table names to exclude from being read. Use a Java regex syntax. Leave empty if no exclusion needed.",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public String excludePattern;
}
