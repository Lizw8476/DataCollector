package com.streamsets.pipeline.lib.redis;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum DataType implements Label {
   STRING("String"),
   LIST("List"),
   HASH("Hash"),
   SET("Set");

   private String label;

   private DataType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static DataType[] $values() {
      return new DataType[]{STRING, LIST, HASH, SET};
   }
}
