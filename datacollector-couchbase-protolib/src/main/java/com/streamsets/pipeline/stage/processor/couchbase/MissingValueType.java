package com.streamsets.pipeline.stage.processor.couchbase;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum MissingValueType implements Label {
   PASS("Pass the record along the pipeline unchanged"),
   ERROR("Send to error");

   private final String label;

   private MissingValueType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static MissingValueType[] $values() {
      return new MissingValueType[]{PASS, ERROR};
   }
}
