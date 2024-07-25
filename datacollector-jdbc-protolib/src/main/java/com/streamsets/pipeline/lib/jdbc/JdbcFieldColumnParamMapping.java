package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class JdbcFieldColumnParamMapping extends JdbcFieldColumnMapping {
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      defaultValue = "?",
      label = "Parameterized Value",
      description = "A parameterized value to use in the JDBC insert statement. Must include a ?.",
      displayPosition = 30
   )
   public String paramValue;

   public JdbcFieldColumnParamMapping(String field, String columnName) {
      this(field, columnName, "?");
   }

   public JdbcFieldColumnParamMapping(String field, String columnName, String paramValue) {
      this.field = field;
      this.columnName = columnName;
      this.paramValue = paramValue;
   }

   public JdbcFieldColumnParamMapping() {
   }
}
