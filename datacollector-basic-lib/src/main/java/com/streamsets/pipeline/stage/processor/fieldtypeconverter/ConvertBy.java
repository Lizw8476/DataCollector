package com.streamsets.pipeline.stage.processor.fieldtypeconverter;

import com.streamsets.pipeline.api.Label;

public enum ConvertBy implements Label {
   BY_FIELD("By Field Name"),
   BY_TYPE("By Data Type");

   private String label;

   private ConvertBy(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static ConvertBy[] $values() {
      return new ConvertBy[]{BY_FIELD, BY_TYPE};
   }
}
