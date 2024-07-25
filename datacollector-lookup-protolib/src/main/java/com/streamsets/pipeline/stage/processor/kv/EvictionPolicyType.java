package com.streamsets.pipeline.stage.processor.kv;

import com.streamsets.pipeline.api.Label;

public enum EvictionPolicyType implements Label {
   EXPIRE_AFTER_ACCESS("Expire After Last Access"),
   EXPIRE_AFTER_WRITE("Expire After Last Write");

   private final String label;

   private EvictionPolicyType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static EvictionPolicyType[] $values() {
      return new EvictionPolicyType[]{EXPIRE_AFTER_ACCESS, EXPIRE_AFTER_WRITE};
   }
}
