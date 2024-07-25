package com.streamsets.pipeline.stage.processor.jdbcmetadata;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.jdbc.SimpleBrandedHikariPoolConfigBean;

public class JdbcMetadataConfigBean {
   @ConfigDef(
      required = false,
      type = Type.STRING,
      elDefs = {RecordEL.class},
      evaluation = Evaluation.EXPLICIT,
      label = "Schema Name",
      displayPosition = 20,
      group = "JDBC"
   )
   public String schemaEL;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      defaultValue = "${record:attribute('tableName')}",
      label = "Table Name",
      description = "Table Names should contain only table names. Schema should be defined in the connection string or schema configuration",
      displayPosition = 30,
      group = "JDBC"
   )
   public String tableNameEL;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.BOOLEAN,
      evaluation = Evaluation.EXPLICIT,
      defaultValue = "true",
      label = "Omit Constraints when Creating Tables",
      description = "Ignore primary key and not-null constraints from the original table when creating new tables",
      displayPosition = 100,
      group = "JDBC"
   )
   public boolean omitConstraintsWhenCreatingTables;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.BOOLEAN,
      evaluation = Evaluation.EXPLICIT,
      defaultValue = "false",
      label = "Query the Origin Table",
      description = "Query the origin table for information related to the table's columns when creating new tables. Use this option only if the origin table is in the same database as the destination table.",
      displayPosition = 105,
      dependsOn = "omitConstraintsWhenCreatingTables",
      triggeredByValue = {"false"},
      group = "JDBC"
   )
   public boolean queryOriginTable;
   @ConfigDefBean
   public SimpleBrandedHikariPoolConfigBean hikariConfigBean;
   @ConfigDefBean
   public DecimalDefaultsConfig decimalDefaultsConfig;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Lowercase Column Names",
      description = "If enabled all column names will be lower cased.",
      displayPosition = 1000,
      group = "ADVANCED"
   )
   public boolean lowercaseColumnNames;
}
