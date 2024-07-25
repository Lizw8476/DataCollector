package com.streamsets.pipeline.hbase.api.common.producer;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum StorageType implements Label {
   TEXT("Text"),
   BINARY("Binary"),
   JSON_STRING("JSON String");

   private String label;

   private StorageType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static StorageType[] $values() {
      return new StorageType[]{TEXT, BINARY, JSON_STRING};
   }
}
