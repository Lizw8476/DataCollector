package com.streamsets.pipeline.lib.salesforce.bulkapiv2;

public enum JobSelector {
   INGEST("ingest"),
   QUERY("query");

   private final String value;

   private JobSelector(String value) {
      this.value = value;
   }

   public String asString() {
      return this.value;
   }

   // $FF: synthetic method
   private static JobSelector[] $values() {
      return new JobSelector[]{INGEST, QUERY};
   }
}
