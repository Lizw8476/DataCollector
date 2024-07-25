package com.streamsets.pipeline.lib.salesforce.bulkapiv2;

public enum HttpAcceptEncoding {
   GZIP("gzip");

   private final String value;

   private HttpAcceptEncoding(String value) {
      this.value = value;
   }

   public String asString() {
      return this.value;
   }

   // $FF: synthetic method
   private static HttpAcceptEncoding[] $values() {
      return new HttpAcceptEncoding[]{GZIP};
   }
}
