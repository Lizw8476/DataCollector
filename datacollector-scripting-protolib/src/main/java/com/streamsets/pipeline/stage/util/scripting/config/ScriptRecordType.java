package com.streamsets.pipeline.stage.util.scripting.config;

import com.streamsets.pipeline.api.Label;

public enum ScriptRecordType implements Label {
   SDC_RECORDS("Data Collector Records"),
   NATIVE_OBJECTS("Native Objects");

   private final String label;

   private ScriptRecordType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static ScriptRecordType[] $values() {
      return new ScriptRecordType[]{SDC_RECORDS, NATIVE_OBJECTS};
   }
}
