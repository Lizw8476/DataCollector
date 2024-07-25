package com.streamsets.pipeline.stage.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum ConnxGroups implements Label {
   JDBC("JDBC"),
   CONNX("Connx"),
   CREDENTIALS("Credentials"),
   CDC("Change Data Capture"),
   LEGACY("Legacy Drivers"),
   ADVANCED("Advanced");

   private final String label;

   private ConnxGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static ConnxGroups[] $values() {
      return new ConnxGroups[]{JDBC, CONNX, CREDENTIALS, CDC, LEGACY, ADVANCED};
   }
}
