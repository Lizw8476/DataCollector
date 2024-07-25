package com.streamsets.pipeline.lib.salesforce;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.operation.UnsupportedOperationAction;
import com.streamsets.pipeline.lib.operation.UnsupportedOperationActionChooserValues;
import java.util.List;

public class ForceTargetConfigBean extends ForceConfigBean {
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Use Bulk API",
      description = "If enabled, records will be read and written via the Salesforce Bulk API, otherwise, the Salesforce SOAP API will be used.",
      displayPosition = 100,
      group = "FORCE"
   )
   public boolean useBulkAPI;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Hard Delete Records",
      dependencies = {@Dependency(
   configName = "useBulkAPI",
   triggeredByValues = {"true"}
)},
      description = "If enabled, deleted records will NOT be moved to the Salesforce Recycle Bin.",
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 105,
      group = "FORCE"
   )
   public boolean hardDelete;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      elDefs = {RecordEL.class},
      evaluation = Evaluation.EXPLICIT,
      defaultValue = "${record:attribute('salesforce.sobjectType')}",
      label = "SObject Type",
      description = "SObject Type - can be literal, such as 'Account', or an expression, like '${record:attribute('type')'}",
      displayPosition = 110,
      group = "FORCE"
   )
   public String sObjectNameTemplate;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "INSERT",
      label = "Default Operation",
      description = "Default operation to perform if sdc.operation.type is not set in record header.",
      displayPosition = 115,
      group = "FORCE"
   )
   @ValueChooserModel(SalesforceOperationChooserValues.class)
   public SalesforceOperationType defaultOperation;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "DISCARD",
      label = "Unsupported Operation Handling",
      description = "Action to take when operation type is not supported",
      displayPosition = 117,
      group = "FORCE"
   )
   @ValueChooserModel(UnsupportedOperationActionChooserValues.class)
   public UnsupportedOperationAction unsupportedAction;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      elDefs = {RecordEL.class},
      evaluation = Evaluation.EXPLICIT,
      defaultValue = "",
      label = "External Id Field",
      description = "External Id for Upsert Operations",
      displayPosition = 118,
      group = "FORCE"
   )
   public String externalIdField;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Field Mapping",
      description = "Mapping from record fields to Salesforce field names.",
      displayPosition = 120,
      group = "FORCE"
   )
   @ListBeanModel
   public List fieldMapping;
}
