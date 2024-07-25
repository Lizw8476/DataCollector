package com.streamsets.pipeline.stage.destination.mapr;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum InsertOrReplace implements Label {
   INSERT("Use MapR Insert API"),
   REPLACE("Use MapR InsertOrReplace API");

   private final String label;

   private InsertOrReplace(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static InsertOrReplace[] $values() {
      return new InsertOrReplace[]{INSERT, REPLACE};
   }
}
