package com.streamsets.pipeline.stage.processor.couchbase;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum LookupType implements Label {
   KV("Key/Value"),
   N1QL("N1QL");

   private final String label;

   private LookupType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static LookupType[] $values() {
      return new LookupType[]{KV, N1QL};
   }
}
