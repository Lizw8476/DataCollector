package com.streamsets.pipeline.stage.origin.http;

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
   TIMEOUT("Timeout Handling"),
   DATA_FORMAT("Data Format"),
   LOGGING("Logging");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{HTTP, PAGINATION, CREDENTIALS, OAUTH2, PROXY, TLS, TIMEOUT, DATA_FORMAT, LOGGING};
   }
}
