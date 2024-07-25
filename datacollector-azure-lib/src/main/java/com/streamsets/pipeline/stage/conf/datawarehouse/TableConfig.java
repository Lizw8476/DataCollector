package com.streamsets.pipeline.stage.conf.datawarehouse;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.datawarehouse.sql.SqlSchemaUtils;
import com.streamsets.pipeline.lib.el.RecordEL;
import java.util.List;
import java.util.regex.Pattern;

public class TableConfig {
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      label = "Schema",
      defaultValue = "dbo",
      displayPosition = 10,
      group = "TABLE_DEF",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
   )
   public String schema;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      label = "Table",
      displayPosition = 20,
      group = "TABLE_DEF",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
   )
   public String destinationTable;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Auto Create Table",
      description = "Enables automatically creating tables when needed",
      displayPosition = 100,
      group = "TABLE_DEF",
      dependencies = {@Dependency(
   configName = "dataDriftEnabled",
   triggeredByValues = {"true"}
)}
   )
   public boolean autoCreateTable = true;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Auto Create Schema",
      description = "Enables automatically creating schemas when needed",
      displayPosition = 101,
      group = "TABLE_DEF",
      dependencies = {@Dependency(
   configName = "autoCreateTable",
   triggeredByValues = {"true"}
)}
   )
   public boolean autoCreateSchema = true;
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "autoCreateTable",
   triggeredByValues = {"true"}
)}
   )
   public PartitionConfig partitionConfig;
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "autoCreateTable",
   triggeredByValues = {"true"}
)}
   )
   public DistributionConfig distributionConfig;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Enable Data Drift",
      description = "Enables creating new columns in tables when new fields appear in records",
      displayPosition = 80,
      group = "TABLE_DEF"
   )
   public boolean dataDriftEnabled = true;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Create New Columns as VARCHAR",
      description = "Create new column as a Varchar instead of inferring the data type from the new field",
      displayPosition = 90,
      group = "TABLE_DEF",
      dependsOn = "dataDriftEnabled",
      triggeredByValue = {"true"}
   )
   public boolean alwaysCreateVarcharColumns;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Propagate Numeric Precision and Scale",
      description = "Creates Numeric fields based on the precision and scale in JDBC header attributes, when available. Otherwise, fields are created with the default Numeric definition (38,0)",
      displayPosition = 95,
      group = "TABLE_DEF",
      dependsOn = "dataDriftEnabled",
      triggeredByValue = {"true"}
   )
   public boolean propagateNumericValues;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Ignore Missing Fields",
      description = "Uses a default value for missing fields instead of creating an error record. Uses the default value defined for the expected data type",
      displayPosition = 100,
      group = "DATA"
   )
   public boolean ignoreMissingFields;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Ignore Fields with Invalid Types",
      description = "Replaces data of an invalid data type instead of generating an error record. Uses the specified default value for the expected data type",
      displayPosition = 105,
      group = "DATA"
   )
   public boolean ignoreFieldsWithInvalidTypes;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Case Insensitive",
      description = "Indicates if column names should be converted to upper case. This affects columns created because of data drift. Field names that are used for column names are also converted to upper case",
      displayPosition = 190,
      group = "TABLE_DEF"
   )
   public boolean caseInsensitive = true;
   private static final Pattern elVarPattern = Pattern.compile("^[^\"\\s]*\\$\\{.*}[^\"\\s]*$");
   private boolean isSchemaElVar;
   private boolean isTableElVar;

   public void init(Target.Context context, List issues) {
      this.isSchemaElVar = elVarPattern.matcher(this.schema).matches();
      this.isTableElVar = elVarPattern.matcher(this.destinationTable).matches();
      this.partitionConfig.init(context, issues);
      this.distributionConfig.init(context, issues);
   }

   public boolean isDataDriftEnabled() {
      return this.dataDriftEnabled;
   }

   public boolean isAlwaysCreateVarcharColumns() {
      return this.alwaysCreateVarcharColumns;
   }

   public boolean propagateNumericValues() {
      return this.propagateNumericValues;
   }

   public boolean isAutoCreateTable() {
      return this.isDataDriftEnabled() && this.autoCreateTable;
   }

   public boolean isAutoCreateSchema() {
      return this.isAutoCreateTable() && this.autoCreateSchema;
   }

   public String getTableReference() {
      return SqlSchemaUtils.getTableReference(this.schema, this.destinationTable, this.caseInsensitive);
   }

   public String getDestinationTable() {
      return this.destinationTable;
   }

   public boolean isTableElVar() {
      return this.isTableElVar;
   }

   public String getSchema() {
      return this.schema;
   }

   public boolean isSchemaElVar() {
      return this.isSchemaElVar;
   }

   public boolean isIgnoreMissingFields() {
      return this.ignoreMissingFields;
   }

   public boolean isIgnoreFieldsWithInvalidTypes() {
      return this.ignoreFieldsWithInvalidTypes;
   }

   public boolean isCaseInsensitive() {
      return this.caseInsensitive;
   }

   public PartitionConfig getPartitionConfig() {
      return this.partitionConfig;
   }

   public DistributionConfig getDistributionConfig() {
      return this.distributionConfig;
   }

   public void setElVars(Record record) {
      this.partitionConfig.setElVars(record);
      this.distributionConfig.setElVars(record);
   }
}
