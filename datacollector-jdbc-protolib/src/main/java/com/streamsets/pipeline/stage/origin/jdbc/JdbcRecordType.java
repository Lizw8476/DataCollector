package com.streamsets.pipeline.stage.origin.jdbc;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum JdbcRecordType implements Label {
   MAP("Map"),
   LIST("List"),
   LIST_MAP("List-Map");

   private final String label;

   private JdbcRecordType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static JdbcRecordType[] $values() {
      return new JdbcRecordType[]{MAP, LIST, LIST_MAP};
   }
}
