package com.streamsets.pipeline.lib.salesforce.bulkapiv2;

public enum ResponseHeader {
   LOCATOR_RESPONSE_HEADER("Sforce-Locator"),
   NUM_RECORDS_RESPONSE_HEADER("Sforce-NumberOfRecords");

   private final String value;

   private ResponseHeader(String value) {
      this.value = value;
   }

   public String asString() {
      return this.value;
   }

   // $FF: synthetic method
   private static ResponseHeader[] $values() {
      return new ResponseHeader[]{LOCATOR_RESPONSE_HEADER, NUM_RECORDS_RESPONSE_HEADER};
   }
}
