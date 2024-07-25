package com.streamsets.pipeline.stage.origin.mysql;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum MySQLBinLogConnectionGroups implements Label {
   MYSQL("MySQL Binary Log"),
   CREDENTIALS("Credentials"),
   ADVANCED("Advanced");

   private final String label;

   private MySQLBinLogConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static MySQLBinLogConnectionGroups[] $values() {
      return new MySQLBinLogConnectionGroups[]{MYSQL, CREDENTIALS, ADVANCED};
   }
}
