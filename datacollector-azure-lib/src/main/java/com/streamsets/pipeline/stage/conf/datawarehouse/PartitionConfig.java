package com.streamsets.pipeline.stage.conf.datawarehouse;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.datawarehouse.error.AzureDataWarehouseErrors;
import com.streamsets.pipeline.lib.el.RecordEL;
import java.util.List;
import java.util.regex.Pattern;

public class PartitionConfig {
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Partition Table",
      description = "Creates table partitioned by specified values",
      displayPosition = 110,
      group = "TABLE_DEF"
   )
   public boolean partitionTable = false;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      defaultValue = "${true}",
      label = "Partition Table Condition",
      description = "Condition for partitioning the table. If left empty, the table will always be partitioned.",
      displayPosition = 115,
      group = "TABLE_DEF",
      dependencies = {@Dependency(
   configName = "partitionTable",
   triggeredByValues = {"true"}
)},
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
   )
   public String partitionTableCondition = "${true}";
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Partition Column",
      description = "Column to partition the table by",
      displayPosition = 120,
      group = "TABLE_DEF",
      dependencies = {@Dependency(
   configName = "partitionTable",
   triggeredByValues = {"true"}
)},
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
   )
   public String partitionColumn;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Partition Values",
      description = "Comma-separated list of boundary values to partition the table by",
      displayPosition = 140,
      group = "TABLE_DEF",
      dependencies = {@Dependency(
   configName = "partitionTable",
   triggeredByValues = {"true"}
)},
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
   )
   public String partitionBoundaries;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      defaultValue = "LOWER",
      label = "Partition Boundary",
      description = "The partition to include the partition values",
      displayPosition = 130,
      group = "TABLE_DEF",
      dependencies = {@Dependency(
   configName = "partitionTable",
   triggeredByValues = {"true"}
)}
   )
   @ValueChooserModel(PartitionBoundaryChooserValues.class)
   public PartitionBoundary partitionBoundaryRange;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Partition Boundary Expression",
      description = "Expression that evaluates to the custom partition boundary you want to use",
      displayPosition = 135,
      group = "TABLE_DEF",
      dependencies = {@Dependency(
   configName = "partitionTable",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "partitionBoundaryRange",
   triggeredByValues = {"OTHER"}
)},
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
   )
   public String partitionBoundaryRangeEl;
   private static final Pattern elVarPattern = Pattern.compile("^[^\"\\s]*\\$\\{.*}[^\"\\s]*$");
   private ELVars elVars;
   private boolean isPartitionColumnEl;
   private ELEval partitionColumnEval;
   private ELEval partitionTableConditionEval;
   private boolean isPartitionBoundariesEl;
   private ELEval partitionBoundariesEval;
   private boolean isPartitionBoundaryRangeEl;
   private ELEval partitionBoundaryRangeEval;

   public void init(Target.Context context, List issues) {
      this.elVars = context.createELVars();
      this.isPartitionColumnEl = elVarPattern.matcher(this.partitionColumn).matches();
      this.partitionColumnEval = context.createELEval("partitionColumn");
      if (this.partitionTable && !elVarPattern.matcher(this.partitionTableCondition).matches()) {
         issues.add(context.createConfigIssue("TABLE_DEF", "config.dataWarehouseConfig.tableConfig.partitionConfig.partitionTableCondition", AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_34, new Object[0]));
      }

      this.partitionTableConditionEval = context.createELEval("partitionTableCondition");
      this.isPartitionBoundariesEl = elVarPattern.matcher(this.partitionBoundaries).matches();
      this.partitionBoundariesEval = context.createELEval("partitionBoundaries");
      this.isPartitionBoundaryRangeEl = this.partitionBoundaryRange.equals(PartitionBoundary.OTHER) && elVarPattern.matcher(this.partitionBoundaryRangeEl).matches();
      this.partitionBoundaryRangeEval = context.createELEval("partitionBoundaryRangeEl");
   }

   public boolean shouldWePartitionTable() {
      return this.partitionTable && (Boolean)this.partitionTableConditionEval.eval(this.elVars, this.partitionTableCondition, Boolean.class);
   }

   public String getPartitionColumn() {
      return this.isPartitionColumnEl ? (String)this.partitionColumnEval.eval(this.elVars, this.partitionColumn, String.class) : this.partitionColumn;
   }

   public PartitionBoundary getPartitionBoundaryRange() {
      return this.isPartitionBoundaryRangeEl ? PartitionBoundary.get((String)this.partitionBoundaryRangeEval.eval(this.elVars, this.partitionBoundaryRangeEl, String.class)) : this.partitionBoundaryRange;
   }

   public String getPartitionBoundaries() {
      return this.isPartitionBoundariesEl ? (String)this.partitionBoundariesEval.eval(this.elVars, this.partitionBoundaries, String.class) : this.partitionBoundaries;
   }

   public void setElVars(Record record) {
      RecordEL.setRecordInContext(this.elVars, record);
   }
}
