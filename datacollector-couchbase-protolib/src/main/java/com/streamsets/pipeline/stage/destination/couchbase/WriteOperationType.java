package com.streamsets.pipeline.stage.destination.couchbase;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum WriteOperationType implements Label {
   INSERT("Insert"),
   REPLACE("Update"),
   UPSERT("Upsert"),
   DELETE("Delete");

   private final String label;

   private WriteOperationType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static WriteOperationType[] $values() {
      return new WriteOperationType[]{INSERT, REPLACE, UPSERT, DELETE};
   }
}
