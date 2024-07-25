package com.streamsets.pipeline.stage.origin.jdbc.cdc.sqlserver;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum RecordFormat implements Label {
   BASIC("Basic", 1),
   DISCARD_BEFORE_UPDATE("Basic discarding 'Before Update' records", 2),
   RICH("Rich", 3);

   private final String label;
   private final int code;

   private RecordFormat(String label, int code) {
      this.label = label;
      this.code = code;
   }

   public String getLabel() {
      return this.label;
   }

   public int getCode() {
      return this.code;
   }

   // $FF: synthetic method
   private static RecordFormat[] $values() {
      return new RecordFormat[]{BASIC, DISCARD_BEFORE_UPDATE, RICH};
   }
}
