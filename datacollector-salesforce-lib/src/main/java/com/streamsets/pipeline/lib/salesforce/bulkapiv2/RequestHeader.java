package com.streamsets.pipeline.lib.salesforce.bulkapiv2;

public enum RequestHeader {
   AUTHORIZATION("Authorization"),
   CONTENT_TYPE("Content-Type"),
   ACCEPT("Accept"),
   ACCEPT_ENCODING("Accept-Encoding");

   private final String value;

   private RequestHeader(String value) {
      this.value = value;
   }

   public String asString() {
      return this.value;
   }

   // $FF: synthetic method
   private static RequestHeader[] $values() {
      return new RequestHeader[]{AUTHORIZATION, CONTENT_TYPE, ACCEPT, ACCEPT_ENCODING};
   }
}
