package com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain;

import com.streamsets.pipeline.lib.salesforce.DataType;

public class SalesforceFieldDescriptor {
   private final String sfField;
   private final String sdcField;
   private final String defaultValue;
   private final DataType dataType;

   public SalesforceFieldDescriptor(String sfField, String sdcField, String defaultValue, DataType dataType) {
      this.sfField = sfField;
      this.sdcField = sdcField;
      this.defaultValue = defaultValue;
      this.dataType = dataType;
   }

   public String getSfField() {
      return this.sfField;
   }

   public String getSdcField() {
      return this.sdcField;
   }

   public String getDefaultValue() {
      return this.defaultValue;
   }

   public DataType getDataType() {
      return this.dataType;
   }
}
