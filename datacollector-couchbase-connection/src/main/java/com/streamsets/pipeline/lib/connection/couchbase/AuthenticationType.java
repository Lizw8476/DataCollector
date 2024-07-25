package com.streamsets.pipeline.lib.connection.couchbase;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum AuthenticationType implements Label {
   BUCKET("Bucket Authentication"),
   USER("User Authentication");

   private final String label;

   private AuthenticationType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static AuthenticationType[] $values() {
      return new AuthenticationType[]{BUCKET, USER};
   }
}
