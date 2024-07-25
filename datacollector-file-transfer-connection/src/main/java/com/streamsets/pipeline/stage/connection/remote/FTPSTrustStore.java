package com.streamsets.pipeline.stage.connection.remote;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum FTPSTrustStore implements Label {
   ALLOW_ALL("Allow All"),
   FILE("File"),
   REMOTE_TRUSTSTORE("Remote Truststore"),
   JVM_DEFAULT("JVM Default");

   private final String label;

   private FTPSTrustStore(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static FTPSTrustStore[] $values() {
      return new FTPSTrustStore[]{ALLOW_ALL, FILE, REMOTE_TRUSTSTORE, JVM_DEFAULT};
   }
}
