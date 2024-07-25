package com.streamsets.pipeline.lib.jdbc.connection.common;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum JdbcConnectionGroups implements Label {
   JDBC("JDBC"),
   CREDENTIALS("Credentials");

   private final String label;

   private JdbcConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static JdbcConnectionGroups[] $values() {
      return new JdbcConnectionGroups[]{JDBC, CREDENTIALS};
   }
}
