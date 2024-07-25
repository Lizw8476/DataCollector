package com.streamsets.pipeline.stage.destination.http;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum HttpClientTargetGroups implements Label {
   HTTP("HTTP"),
   CREDENTIALS("Credentials"),
   OAUTH2("OAuth 2"),
   PROXY("Proxy"),
   TLS("TLS"),
   DATA_FORMAT("Data Format"),
   RESPONSE("Response"),
   LOGGING("Logging");

   private final String label;

   private HttpClientTargetGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static HttpClientTargetGroups[] $values() {
      return new HttpClientTargetGroups[]{HTTP, CREDENTIALS, OAUTH2, PROXY, TLS, DATA_FORMAT, RESPONSE, LOGGING};
   }
}
