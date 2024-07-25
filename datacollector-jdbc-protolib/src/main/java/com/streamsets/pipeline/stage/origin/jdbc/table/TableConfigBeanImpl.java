package com.streamsets.pipeline.stage.origin.jdbc.table;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TableConfigBeanImpl implements TableConfigBean {
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.STRING,
      label = "Schema",
      defaultValue = "",
      description = "Schema Name",
      displayPosition = 20,
      group = "TABLE"
   )
   public String schema = "";
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.BOOLEAN,
      label = "Enable Table Name List",
      description = "Specify a list of table names or patterns to read. Use a SQL like syntax",
      defaultValue = "false",
      displayPosition = 30,
      group = "TABLE"
   )
   public boolean isTablePatternListProvided = false;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.STRING,
      label = "Table Name Pattern",
      description = "Pattern of the table names to read. Use a SQL like syntax.",
      displayPosition = 35,
      defaultValue = "%",
      group = "TABLE",
      dependsOn = "isTablePatternListProvided",
      triggeredByValue = {"false"}
   )
   public String tablePattern;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.LIST,
      label = "Table Name Pattern List",
      description = "List of table name patterns to read. Use a SQL like syntax.",
      displayPosition = 40,
      group = "TABLE",
      dependsOn = "isTablePatternListProvided",
      triggeredByValue = {"true"}
   )
   public List tablePatternList = new ArrayList();
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      label = "Table Exclusion Pattern",
      description = "Pattern of the table names to exclude from being read. Use a Java regex syntax. Leave empty if no exclusion needed.",
      displayPosition = 50,
      group = "TABLE"
   )
   public String tableExclusionPattern;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      label = "Schema Exclusion Pattern",
      description = "Pattern of the schema names to exclude from being read. Use a Java regex syntax. Leave empty if no schema exclusions are needed.",
      displayPosition = 55,
      group = "TABLE"
   )
   public String schemaExclusionPattern;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      label = "Override Offset Columns",
      description = "Overrides the primary key(s) as the offset column(s).",
      displayPosition = 60,
      defaultValue = "false",
      group = "TABLE"
   )
   public boolean overrideDefaultOffsetColumns;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.LIST,
      label = "Offset Columns",
      description = "Specify offset column(s) to override default offset column(s)",
      displayPosition = 70,
      group = "TABLE",
      dependsOn = "overrideDefaultOffsetColumns",
      triggeredByValue = {"true"}
   )
   @ListBeanModel
   public List offsetColumns = new ArrayList();
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.MAP,
      label = "Initial Offset",
      description = "Configure the initial offset value for each offset column.",
      displayPosition = 80,
      group = "TABLE",
      elDefs = {TimeNowEL.class, TimeEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public Map offsetColumnToInitialOffsetValue = new LinkedHashMap();
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.MAP,
      label = "Last Offset",
      description = "Configure the last offset value for each offset column.",
      displayPosition = 85,
      group = "TABLE",
      elDefs = {TimeNowEL.class, TimeEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public Map offsetColumnToLastOffsetValue = new LinkedHashMap();
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      label = "Enable Non-Incremental Load",
      description = "Use non-incremental loading for any tables that do not have suitable keys or offset column overrides defined.  Progress within the table will not be tracked.",
      displayPosition = 90,
      defaultValue = "true",
      group = "TABLE"
   )
   public boolean enableNonIncremental = true;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Multithreaded Partition Processing Mode",
      description = "Multithreaded processing of partitions mode. Required (validation error if not possible), Best effort (use if possible, but don't fail validation if not), or disabled (no partitioning).",
      displayPosition = 100,
      defaultValue = "DISABLED",
      group = "TABLE"
   )
   @ValueChooserModel(PartitioningModeChooserValues.class)
   public PartitioningMode partitioningMode;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      label = "Partition Size",
      description = "Controls the size of partitions.  This value represents the range of values that will be covered by a single partition.",
      displayPosition = 110,
      defaultValue = "1000000",
      group = "TABLE",
      dependsOn = "partitioningMode",
      triggeredByValue = {"BEST_EFFORT", "REQUIRED"}
   )
   public String partitionSize;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.NUMBER,
      label = "Max Partitions",
      description = "The maximum number of partitions that can be processed at once. Includes active partitions with rows left to read and completed partitions before they are pruned.",
      displayPosition = 120,
      defaultValue = "-1",
      group = "TABLE",
      dependsOn = "partitioningMode",
      triggeredByValue = {"BEST_EFFORT", "REQUIRED"},
      min = -1L
   )
   public int maxNumActivePartitions;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.STRING,
      label = "Offset Column Conditions",
      description = "Additional conditions to apply for the offset column when a query is issued. These conditions will be a logical AND with last offset value filter already applied by default.",
      displayPosition = 200,
      group = "TABLE",
      elDefs = {OffsetColumnEL.class, TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String extraOffsetColumnConditions;

   public TableConfigBeanImpl() {
      this.partitioningMode = PARTITIONING_MODE_DEFAULT_VALUE;
      this.partitionSize = "1000000";
      this.maxNumActivePartitions = -1;
   }

   public String getSchema() {
      return this.schema;
   }

   public boolean isTablePatternListProvided() {
      return this.isTablePatternListProvided;
   }

   public String getTablePattern() {
      return this.tablePattern;
   }

   public List getTablePatternList() {
      return this.tablePatternList;
   }

   public String getTableExclusionPattern() {
      return this.tableExclusionPattern;
   }

   public String getSchemaExclusionPattern() {
      return this.schemaExclusionPattern;
   }

   public boolean isOverrideDefaultOffsetColumns() {
      return this.overrideDefaultOffsetColumns;
   }

   public List getOffsetColumns() {
      return this.offsetColumns;
   }

   public Map getOffsetColumnToInitialOffsetValue() {
      return this.offsetColumnToInitialOffsetValue;
   }

   public Map getOffsetColumnToLastOffsetValue() {
      return this.offsetColumnToLastOffsetValue;
   }

   public boolean isEnableNonIncremental() {
      return this.enableNonIncremental;
   }

   public PartitioningMode getPartitioningMode() {
      return this.partitioningMode;
   }

   public String getPartitionSize() {
      return this.partitionSize;
   }

   public int getMaxNumActivePartitions() {
      return this.maxNumActivePartitions;
   }

   public String getExtraOffsetColumnConditions() {
      return this.extraOffsetColumnConditions;
   }
}
