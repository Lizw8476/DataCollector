package com.streamsets.pipeline.stage.kinetica;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   CONNECTION("Connection"),
   CREDENTIALS("Credentials"),
   TABLE("Table");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{CONNECTION, CREDENTIALS, TABLE};
   }
}
