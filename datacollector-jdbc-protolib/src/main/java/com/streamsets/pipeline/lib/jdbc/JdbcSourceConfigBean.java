package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.OffsetEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.stage.origin.jdbc.JdbcRecordType;
import com.streamsets.pipeline.stage.origin.jdbc.JdbcRecordTypeChooserValues;

public final class JdbcSourceConfigBean {
   private static final String SQL_QUERY_DEFAULT = "SELECT * FROM <table_name> WHERE <primaryKey> > ${OFFSET} ORDER BY <primaryKey>";
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Incremental Mode",
      description = "Disabling Incremental Mode will always substitute the value in Initial Offset in place of ${OFFSET} instead of the most recent value of <offsetColumn>.",
      displayPosition = 15,
      group = "JDBC"
   )
   public boolean isIncrementalMode = true;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.TEXT,
      mode = Mode.SQL,
      label = "SQL Query",
      defaultValue = "SELECT * FROM <table_name> WHERE <primaryKey> > ${OFFSET} ORDER BY <primaryKey>",
      description = "SELECT <offset column>, ... FROM <table name> WHERE <offset column>  >  ${OFFSET} ORDER BY <offset column>",
      elDefs = {OffsetEL.class},
      displayPosition = 20,
      group = "JDBC"
   )
   public String query;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.STRING,
      label = "Initial Offset",
      defaultValue = "0",
      description = "Initial value to insert for ${offset}. Subsequent queries will use the result of the Next Offset Query",
      displayPosition = 40,
      group = "JDBC"
   )
   public String initialOffset;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.STRING,
      label = "Offset Column",
      description = "Column checked to track current offset.",
      displayPosition = 50,
      group = "JDBC"
   )
   public String offsetColumn;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      defaultValue = "LIST_MAP",
      label = "Root Field Type",
      displayPosition = 130,
      group = "JDBC"
   )
   @ValueChooserModel(JdbcRecordTypeChooserValues.class)
   public JdbcRecordType jdbcRecordType;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      defaultValue = "${10 * SECONDS}",
      label = "Query Interval",
      displayPosition = 140,
      elDefs = {TimeEL.class},
      evaluation = Evaluation.IMPLICIT,
      group = "JDBC",
      min = 0L
   )
   public long queryInterval;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      label = "Transaction ID Column Name",
      description = "When reading a change data table, column identifying the transaction the change belongs to.",
      displayPosition = 180,
      group = "CDC"
   )
   public String txnIdColumnName;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Max Transaction Size",
      description = "If transactions exceed this size, they will be applied in multiple batches.",
      defaultValue = "10000",
      displayPosition = 190,
      group = "CDC",
      min = 0L
   )
   public int txnMaxSize;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      label = "Create JDBC Header Attributes",
      description = "Generates record header attributes that provide additional details about source data, such as the original data type or source table name.",
      defaultValue = "true",
      displayPosition = 200,
      group = "ADVANCED"
   )
   public boolean createJDBCNsHeaders = true;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      label = "JDBC Header Prefix",
      description = "Prefix for the header attributes, used as follows: <prefix>.<field name>.<type of information>. For example: jdbc.<field name>.precision and jdbc.<field name>.scale",
      defaultValue = "jdbc.",
      displayPosition = 210,
      group = "ADVANCED",
      dependsOn = "createJDBCNsHeaders",
      triggeredByValue = {"true"}
   )
   public String jdbcNsHeaderPrefix = "jdbc.";
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.BOOLEAN,
      label = "Disable Query Validation",
      description = "Disables the validation query and does not validate query formatting such as presence of ${OFFSET} or ORDER BY clause.",
      defaultValue = "false",
      displayPosition = 220,
      group = "ADVANCED"
   )
   public boolean disableValidation = false;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "On Unknown Type",
      description = "Action that should be performed when an unknown type is detected in the result set.",
      defaultValue = "STOP_PIPELINE",
      displayPosition = 230,
      group = "ADVANCED"
   )
   @ValueChooserModel(UnknownTypeActionChooserValues.class)
   public UnknownTypeAction unknownTypeAction;

   public JdbcSourceConfigBean() {
      this.unknownTypeAction = UnknownTypeAction.STOP_PIPELINE;
   }
}
