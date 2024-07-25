package com.streamsets.pipeline.lib.datawarehouse.sql.table;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.datawarehouse.error.AzureDataWarehouseErrors;
import com.streamsets.pipeline.stage.conf.datawarehouse.AzureDataWarehouseGroups;
import java.util.ArrayList;
import java.util.List;

public class RejectOptions {
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "NONE",
      label = "Reject Type",
      description = "Determines if the associated Reject Value is defined as a literal value or a percentage",
      displayPosition = 130,
      group = "TABLE_DEF",
      dependsOn = "autoCreateTable^",
      triggeredByValue = {"true"}
   )
   @ValueChooserModel(RejectTypeChooserValues.class)
   public RejectType rejectType;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "0",
      label = "Reject Value",
      description = "The query will fail when the number of rejected rows exceeds this value",
      displayPosition = 140,
      group = "TABLE_DEF",
      dependencies = {@Dependency(
   configName = "autoCreateTable^",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "rejectType",
   triggeredByValues = {"VALUE", "PERCENTAGE"}
)},
      min = 0L,
      max = 2147483647L
   )
   public int rejectValue;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Reject Sample Value",
      description = "Number of rows to attempt to retrieve before recalculating the percentage of rejected rows",
      displayPosition = 150,
      group = "TABLE_DEF",
      dependencies = {@Dependency(
   configName = "autoCreateTable^",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "rejectType",
   triggeredByValues = {"PERCENTAGE"}
)},
      min = 0L,
      max = 2147483647L
   )
   public int rejectSampleValue;

   public String getRejectOptionForQuery() {
      return this.rejectType == RejectType.PERCENTAGE ? String.format("REJECT_TYPE = %s,%n REJECT_VALUE = %s,%n REJECT_SAMPLE_VALUE = %s", this.rejectType.name(), this.rejectValue, this.rejectSampleValue) : String.format("REJECT_TYPE = %s,%n REJECT_VALUE = %s", this.rejectType.name(), this.rejectValue);
   }

   public List init(Target.Context context) {
      List issues = new ArrayList();
      if (this.rejectType == RejectType.PERCENTAGE && this.rejectValue > 100) {
         issues.add(context.createConfigIssue(AzureDataWarehouseGroups.TABLE_DEF.name(), "conf.tableConfigBean.rejectOptions.rejectValue", AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_12, new Object[0]));
      }

      return issues;
   }
}
