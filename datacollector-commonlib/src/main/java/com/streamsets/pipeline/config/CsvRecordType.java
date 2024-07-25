package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum CsvRecordType implements Label {
   LIST("List"),
   LIST_MAP("List-Map");

   private final String label;

   private CsvRecordType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static CsvRecordType[] $values() {
      return new CsvRecordType[]{LIST, LIST_MAP};
   }
}
