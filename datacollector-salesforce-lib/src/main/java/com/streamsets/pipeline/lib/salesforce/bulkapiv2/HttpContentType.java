package com.streamsets.pipeline.lib.salesforce.bulkapiv2;

public enum HttpContentType {
   TEXT_CSV("text/csv"),
   TEXT_CSV_CHARSET_UTF_8("text/csv; charset=UTF-8"),
   APPLICATION_JSON("application/json"),
   APPLICATION_JSON_CHARSET_UTF_8("application/json; charset=UTF-8");

   private final String value;

   private HttpContentType(String value) {
      this.value = value;
   }

   public String asString() {
      return this.value;
   }

   // $FF: synthetic method
   private static HttpContentType[] $values() {
      return new HttpContentType[]{TEXT_CSV, TEXT_CSV_CHARSET_UTF_8, APPLICATION_JSON, APPLICATION_JSON_CHARSET_UTF_8};
   }
}
