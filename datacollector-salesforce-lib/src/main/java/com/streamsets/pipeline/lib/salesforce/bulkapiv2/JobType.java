package com.streamsets.pipeline.lib.salesforce.bulkapiv2;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum JobType {
   CLASSIC("Classic"),
   V2_QUERY("V2Query"),
   V2_INGEST("V2Ingest");

   private final String value;

   @JsonCreator
   private JobType(String value) {
      this.value = value;
   }

   @JsonValue
   public String asString() {
      return this.value;
   }

   // $FF: synthetic method
   private static JobType[] $values() {
      return new JobType[]{CLASSIC, V2_QUERY, V2_INGEST};
   }
}
