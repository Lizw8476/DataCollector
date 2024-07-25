package com.streamsets.pipeline.stage.origin.jdbc.cdc.definition;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum OracleCDCOriginGroup implements Label {
   ORACLE("Oracle"),
   DATA("Data"),
   CONNECTION("Connection"),
   JDBC("JDBC"),
   CREDENTIALS("Credentials"),
   RESILIENCE("Resilience"),
   TUNING("Tuning"),
   WORKBENCH("Workbench");

   private final String label;

   private OracleCDCOriginGroup(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static OracleCDCOriginGroup[] $values() {
      return new OracleCDCOriginGroup[]{ORACLE, DATA, CONNECTION, JDBC, CREDENTIALS, RESILIENCE, TUNING, WORKBENCH};
   }
}
