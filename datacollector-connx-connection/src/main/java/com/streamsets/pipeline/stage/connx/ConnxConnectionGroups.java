package com.streamsets.pipeline.stage.connx;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum ConnxConnectionGroups implements Label {
   JDBC("JDBC"),
   CREDENTIALS("Credentials");

   private final String label;

   private ConnxConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static ConnxConnectionGroups[] $values() {
      return new ConnxConnectionGroups[]{JDBC, CREDENTIALS};
   }
}
