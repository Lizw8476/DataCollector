package com.streamsets.pipeline.lib.lineage;

import com.streamsets.pipeline.api.Label;

public enum LineageEventKeyType implements Label {
   LEVEL_1("level1"),
   LEVEL_2("level2"),
   LEVEL_3("level3"),
   FIELDS("fields"),
   FIELD_NAME("fieldName"),
   FIELD_TYPE("fieldType"),
   ASSET("assetType");

   private String label;

   private LineageEventKeyType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static LineageEventKeyType[] $values() {
      return new LineageEventKeyType[]{LEVEL_1, LEVEL_2, LEVEL_3, FIELDS, FIELD_NAME, FIELD_TYPE, ASSET};
   }
}
