package com.streamsets.pipeline.stage.processor.parser.sql;

import com.streamsets.pipeline.api.Label;

public enum Groups implements Label {
   PARSE("Parse"),
   JDBC("JDBC"),
   CREDENTIALS("Credentials");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{PARSE, JDBC, CREDENTIALS};
   }
}
