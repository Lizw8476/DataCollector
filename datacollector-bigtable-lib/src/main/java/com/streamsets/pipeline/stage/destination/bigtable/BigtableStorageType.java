package com.streamsets.pipeline.stage.destination.bigtable;

import com.streamsets.pipeline.api.Label;

public enum BigtableStorageType implements Label {
   TEXT("Text"),
   BINARY("Binary");

   private String label;

   private BigtableStorageType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static BigtableStorageType[] $values() {
      return new BigtableStorageType[]{TEXT, BINARY};
   }
}
