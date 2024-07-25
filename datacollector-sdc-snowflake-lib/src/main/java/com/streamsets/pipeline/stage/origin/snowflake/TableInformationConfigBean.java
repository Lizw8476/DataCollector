package com.streamsets.pipeline.stage.origin.snowflake;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class TableInformationConfigBean {
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      label = "Name Pattern",
      description = "Table or View name pattern. Use an SQL like syntax.",
      displayPosition = 10,
      group = "TABLE_DEFINITION"
   )
   public String inclusionPattern;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.STRING,
      label = "Exclusion Pattern",
      description = "Pattern of the table or view names to exclude from being read. Use a Java regex syntax. Leave empty if no exclusion is needed.",
      displayPosition = 20,
      group = "TABLE_DEFINITION"
   )
   public String exclusionPattern;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.STRING,
      label = "Where Clause",
      description = "Where clause to use to filter rows",
      displayPosition = 30,
      group = "TABLE_DEFINITION"
   )
   public String whereClause;
}
