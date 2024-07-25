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
import java.util.List;

public class JdbcTeeProcessorConfigBean {
   @ConfigDef(
      required = false,
      type = Type.STRING,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      label = "Schema Name",
      defaultValue = "",
      description = "Field can contain an expression with time and record functions to specify multiple schema names.",
      displayPosition = 19,
      group = "JDBC"
   )
   public String schema;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      defaultValue = "${record:attribute('tableName')}",
      label = "Table Name",
      description = "Table Names should contain only table names. Schema should be defined in the connection string or schema configuration",
      displayPosition = 20,
      group = "JDBC"
   )
   public String tableNameTemplate;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "Field to Column Mapping",
      description = "Optionally specify additional field mappings when input field name and column name don't match.",
      displayPosition = 30,
      group = "JDBC"
   )
   @ListBeanModel
   public List customMappings;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Generated Column Mappings",
      defaultValue = "",
      description = "Mappings from generated columns to field names",
      displayPosition = 40,
      group = "JDBC"
   )
   @ListBeanModel
   public List generatedColumnMappings;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Enclose Table Name",
      description = "Use for lower or mixed-case database, table and field names. Select only when the database or tables were created with quotation marks around the names.",
      displayPosition = 40,
      group = "JDBC",
      defaultValue = "false"
   )
   public boolean encloseTableName;
   @ConfigDef(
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
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "Default Operation",
      description = "Default operation to perform if sdc.operation.type is not set in record header.",
      displayPosition = 40,
      group = "JDBC"
   )
   @ValueChooserModel(JDBCOperationChooserValues.class)
   public JDBCOperationType defaultOperation;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "DISCARD",
      label = "Unsupported Operation Handling",
      description = "Action to take when operation type is not supported",
      displayPosition = 50,
      group = "JDBC"
   )
   @ValueChooserModel(UnsupportedOperationActionChooserValues.class)
   public UnsupportedOperationAction unsupportedAction;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Use Multi-Row Operation",
      description = "Whether to generate multi-row INSERT statements instead of batches of single-row INSERTs",
      displayPosition = 60,
      group = "JDBC"
   )
   public boolean useMultiRowOp;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "-1",
      label = "Statement Parameter Limit",
      description = "The maximum number of prepared statement parameters allowed in each batch insert statement when using multi-row inserts. Set to -1 to disable limit.",
      dependsOn = "useMultiRowOp",
      triggeredByValue = {"true"},
      displayPosition = 60,
      group = "JDBC"
   )
   public int maxPrepStmtParameters = -1;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Rollback Batch on Error",
      description = "Whether or not to rollback the entire batch on error. Some JDBC drivers provide informationabout individual failed rows, and can insert partial batches.",
      displayPosition = 70,
      group = "JDBC"
   )
   public boolean rollbackOnError;
}
