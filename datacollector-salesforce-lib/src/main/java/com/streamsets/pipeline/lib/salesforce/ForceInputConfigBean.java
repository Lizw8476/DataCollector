package com.streamsets.pipeline.lib.salesforce;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class ForceInputConfigBean extends ForceConfigBean {
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Create Salesforce Attributes",
      description = "Generates record header and field attributes that provide additional details about source data, such as the source object and original data type.",
      defaultValue = "true",
      displayPosition = 130,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   public boolean createSalesforceNsHeaders = true;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Salesforce Attribute Prefix",
      description = "Prefix for the header and field attributes, used as follows: <prefix>.<type of information>. For example: salesforce.precision and salesforce.scale",
      defaultValue = "salesforce.",
      displayPosition = 140,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED",
      dependsOn = "createSalesforceNsHeaders",
      triggeredByValue = {"true"}
   )
   public String salesforceNsHeaderPrefix = "salesforce.";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Mismatched Types Behavior",
      description = "How to handle fields with types that do not match the schema.",
      defaultValue = "PRESERVE_DATA",
      displayPosition = 310,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   @ValueChooserModel(MismatchedTypesOptionChooserValues.class)
   public MismatchedTypesOption mismatchedTypesOption;

   public ForceInputConfigBean() {
      this.mismatchedTypesOption = MismatchedTypesOption.PRESERVE_DATA;
   }
}
