package com.streamsets.pipeline.stage.conf.datawarehouse;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.datawarehouse.error.AzureDataWarehouseErrors;
import com.streamsets.pipeline.lib.el.RecordEL;
import java.util.List;
import java.util.regex.Pattern;

public class DistributionConfig {
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Distribute Table",
      description = "Creates table distributed by the hash of the specified columns",
      displayPosition = 150,
      group = "TABLE_DEF"
   )
   public boolean distributeTable = false;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      defaultValue = "${true}",
      label = "Distribute Table Condition",
      description = "Condition for distributing the table. If left empty, the table will always be distributed.",
      displayPosition = 155,
      group = "TABLE_DEF",
      dependencies = {@Dependency(
   configName = "distributeTable",
   triggeredByValues = {"true"}
)},
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
   )
   public String distributeTableCondition = "${true}";
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Distribution Columns",
      description = "Comma-separated list of columns used to distribute data to the table",
      displayPosition = 160,
      group = "TABLE_DEF",
      dependencies = {@Dependency(
   configName = "distributeTable",
   triggeredByValues = {"true"}
)},
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
   )
   public String distributionColumns;
   private static final Pattern elVarPattern = Pattern.compile("^[^\"\\s]*\\$\\{.*}[^\"\\s]*$");
   private ELVars elVars;
   private ELEval distributeTableConditionEval;
   private boolean isDistributionColumnsEl;
   private ELEval distributionColumnsEval;

   public void init(Target.Context context, List issues) {
      this.elVars = context.createELVars();
      if (this.distributeTable && !elVarPattern.matcher(this.distributeTableCondition).matches()) {
         issues.add(context.createConfigIssue("TABLE_DEF", "config.dataWarehouseConfig.tableConfig.distributionConfig.distributeTableCondition", AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_34, new Object[0]));
      }

      this.distributeTableConditionEval = context.createELEval("distributeTableCondition");
      this.isDistributionColumnsEl = elVarPattern.matcher(this.distributionColumns).matches();
      this.distributionColumnsEval = context.createELEval("partitionColumn");
   }

   public boolean shouldWeDistributeTable() {
      return this.distributeTable && (Boolean)this.distributeTableConditionEval.eval(this.elVars, this.distributeTableCondition, Boolean.class);
   }

   public String getDistributionColumns() {
      return this.isDistributionColumnsEl ? (String)this.distributionColumnsEval.eval(this.elVars, this.distributionColumns, String.class) : this.distributionColumns;
   }

   public void setElVars(Record record) {
      RecordEL.setRecordInContext(this.elVars, record);
   }
}
