package com.streamsets.pipeline.stage.processor.http;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   HTTP("HTTP"),
   PAGINATION("Pagination"),
   CREDENTIALS("Credentials"),
   OAUTH2("OAuth 2"),
   PROXY("Proxy"),
   TLS("TLS"),
   DATA_FORMAT("Data Format"),
   BATCH_REQUEST_DATA_FORMAT("Batch Request Data Format"),
   LOGGING("Logging"),
   TIMEOUT("Timeout");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{HTTP, PAGINATION, CREDENTIALS, OAUTH2, PROXY, TLS, DATA_FORMAT, BATCH_REQUEST_DATA_FORMAT, LOGGING, TIMEOUT};
   }
}
