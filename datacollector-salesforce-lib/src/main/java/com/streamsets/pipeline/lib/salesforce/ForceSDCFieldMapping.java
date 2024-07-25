package com.streamsets.pipeline.lib.salesforce;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class ForceSDCFieldMapping {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Salesforce Field",
      description = "The Salesforce field name.",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC
   )
   public String salesforceField;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "SDC Field",
      description = "The field in the record to receive the value.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String sdcField;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Default Value",
      description = "The default value to be used when Salesforce returns no row. If not set, the Missing Values Behavior applies.",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC
   )
   public String defaultValue;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "USE_SALESFORCE_TYPE",
      label = "Data Type",
      description = "The field type. By default, the field type from Salesforce will be used. But if the field type is provided, it will overwrite the Salesforce type. Note that if the default value is provided, the field type must also be provided.",
      displayPosition = 40
   )
   @ValueChooserModel(DataTypeChooserValues.class)
   public DataType dataType;

   public ForceSDCFieldMapping(String salesforceField, String sdcField) {
      this(salesforceField, sdcField, "", DataType.USE_SALESFORCE_TYPE);
   }

   public ForceSDCFieldMapping(String salesforceField, String sdcField, String defaultValue, DataType dataType) {
      this.salesforceField = salesforceField;
      this.sdcField = sdcField;
      this.defaultValue = defaultValue;
      this.dataType = dataType;
   }

   public ForceSDCFieldMapping() {
   }
}
