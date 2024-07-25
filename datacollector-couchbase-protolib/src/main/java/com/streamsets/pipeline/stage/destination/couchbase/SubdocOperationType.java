package com.streamsets.pipeline.stage.destination.couchbase;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum SubdocOperationType implements Label {
   DEFAULT("Default"),
   INSERT("Insert"),
   REPLACE("Replace"),
   UPSERT("Upsert"),
   DELETE("Delete"),
   ARRAY_PREPEND("Array Prepend"),
   ARRAY_APPEND("Array Append"),
   ARRAY_ADD_UNIQUE("Array Add Unique");

   private final String label;

   private SubdocOperationType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static SubdocOperationType[] $values() {
      return new SubdocOperationType[]{DEFAULT, INSERT, REPLACE, UPSERT, DELETE, ARRAY_PREPEND, ARRAY_APPEND, ARRAY_ADD_UNIQUE};
   }
}
