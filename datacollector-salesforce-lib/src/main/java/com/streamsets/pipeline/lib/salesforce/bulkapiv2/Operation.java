package com.streamsets.pipeline.lib.salesforce.bulkapiv2;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum Operation {
   INSERT("insert"),
   DELETE("delete"),
   HARD_DELETE("hardDelete"),
   UPDATE("update"),
   UPSERT("upsert"),
   QUERY("query"),
   QUERY_ALL("queryAll");

   private final String value;

   @JsonCreator
   private Operation(String value) {
      this.value = value;
   }

   @JsonValue
   public String asString() {
      return this.value;
   }

   public boolean isQuery() {
      return this.value.startsWith(QUERY.value);
   }

   // $FF: synthetic method
   private static Operation[] $values() {
      return new Operation[]{INSERT, DELETE, HARD_DELETE, UPDATE, UPSERT, QUERY, QUERY_ALL};
   }
}
