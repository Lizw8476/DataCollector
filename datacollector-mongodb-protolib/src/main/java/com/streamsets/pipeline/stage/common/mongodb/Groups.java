package com.streamsets.pipeline.stage.common.mongodb;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   MONGODB("MongoDB"),
   LOOKUP("Lookup"),
   CREDENTIALS("Credentials"),
   ADVANCED("Advanced");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{MONGODB, LOOKUP, CREDENTIALS, ADVANCED};
   }
}
