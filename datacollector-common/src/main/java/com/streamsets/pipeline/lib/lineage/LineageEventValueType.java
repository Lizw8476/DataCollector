package com.streamsets.pipeline.lib.lineage;

import com.streamsets.pipeline.api.Label;

public enum LineageEventValueType implements Label {
   DATABASE("database"),
   TABLE("table"),
   FILE("file"),
   STREAM("stream"),
   NONE("none");

   private String label;

   private LineageEventValueType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static LineageEventValueType[] $values() {
      return new LineageEventValueType[]{DATABASE, TABLE, FILE, STREAM, NONE};
   }
}
