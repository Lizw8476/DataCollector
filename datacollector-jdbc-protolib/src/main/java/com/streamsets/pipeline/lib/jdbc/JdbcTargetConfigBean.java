package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.operation.ChangeLogFormat;
import com.streamsets.pipeline.lib.operation.ChangeLogFormatChooserValues;
import com.streamsets.pipeline.lib.operation.UnsupportedOperationAction;
import com.streamsets.pipeline.lib.operation.UnsupportedOperationActionChooserValues;
import java.util.Collections;
import java.util.List;

public class JdbcTargetConfigBean {
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.STRING,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      label = "Schema Name",
      defaultValue = "",
      description = "You can use an expression with time and record functions to specify multiple schema names.",
      displayPosition = 20,
      group = "JDBC"
   )
   public String schema;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      label = "Table Name",
      description = "Table Names should contain only table names. Schema should be defined in the connection string or schema configuration",
      displayPosition = 30,
      group = "JDBC"
   )
   public String tableNameTemplate;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.MODEL,
      defaultValue = "[]",
      label = "Field to Column Mapping",
      description = "Optionally specify additional field mappings when input field name and column name don't match.",
      displayPosition = 40,
      group = "JDBC"
   )
   @ListBeanModel
   public List columnNames;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      label = "Enclose Object Names",
      description = "Use for lower or mixed-case database, table and field names. Select only when the database or tables were created with quotation marks around the names.",
      displayPosition = 40,
      group = "JDBC",
      defaultValue = "false"
   )
   public boolean encloseTableName;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.MODEL,
      label = "Change Log Format",
      defaultValue = "NONE",
      description = "If input is a change data capture log, specify the format.",
      displayPosition = 40,
      group = "JDBC"
   )
   @ValueChooserModel(ChangeLogFormatChooserValues.class)
   public ChangeLogFormat changeLogFormat;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      defaultValue = "INSERT",
      label = "Default Operation",
      description = "Default operation to perform if sdc.operation.type is not set in record header.",
      displayPosition = 50,
      group = "JDBC"
   )
   @ValueChooserModel(JDBCOperationChooserValues.class)
   public JDBCOperationType defaultOperation;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      defaultValue = "DISCARD",
      label = "Unsupported Operation Handling",
      description = "Action to take when operation type is not supported",
      displayPosition = 60,
      group = "JDBC"
   )
   @ValueChooserModel(UnsupportedOperationActionChooserValues.class)
   public UnsupportedOperationAction unsupportedAction;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Use Multi-Row Operation",
      description = "Select to generate multi-row INSERT and DELETE. Significantly improves performance, but not all databases are supporting the syntax.",
      displayPosition = 60,
      group = "JDBC"
   )
   public boolean useMultiRowInsert;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      defaultValue = "-1",
      label = "Statement Parameter Limit",
      description = "The maximum number of prepared statement parameters allowed in each batch insert statement when using multi-row inserts. Set to -1 to disable limit.",
      dependsOn = "useMultiRowInsert",
      triggeredByValue = {"true"},
      displayPosition = 60,
      group = "JDBC"
   )
   public int maxPrepStmtParameters;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Rollback Batch on Error",
      description = "Whether or not to rollback the entire batch on error. Some JDBC drivers provide information about individual failed rows, and can insert partial batches.",
      displayPosition = 70,
      group = "JDBC"
   )
   public boolean rollbackOnError;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.LIST,
      label = "Data SQLSTATE Codes",
      description = "SQLSTATE codes to treat as data errors. Records that trigger these codes are treated as error records.",
      displayPosition = 1000,
      group = "ADVANCED"
   )
   public List customDataSqlStateCodes;

   public JdbcTargetConfigBean() {
      this.defaultOperation = JDBCOperationType.INSERT;
      this.customDataSqlStateCodes = Collections.emptyList();
   }
}
