package com.streamsets.pipeline.lib.salesforce;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class ForceFieldMapping {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "SDC Field",
      description = "The field in the incoming record.",
      displayPosition = 10
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String sdcField;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Salesforce Field",
      description = "The Salesforce field name.",
      displayPosition = 20
   )
   public String salesforceField;

   public ForceFieldMapping(String sdcField, String salesforceField) {
      this.sdcField = sdcField;
      this.salesforceField = salesforceField;
   }

   public ForceFieldMapping() {
   }
}
