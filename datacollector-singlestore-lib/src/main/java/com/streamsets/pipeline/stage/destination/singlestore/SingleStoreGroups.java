package com.streamsets.pipeline.stage.destination.singlestore;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum SingleStoreGroups implements Label {
   JDBC("JDBC"),
   CREDENTIALS("Credentials"),
   ADVANCED("Advanced");

   private final String label;

   private SingleStoreGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static SingleStoreGroups[] $values() {
      return new SingleStoreGroups[]{JDBC, CREDENTIALS, ADVANCED};
   }
}
