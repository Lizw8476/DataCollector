package com.streamsets.pipeline.lib.kafka.connection;

import com.streamsets.pipeline.api.Label;

public enum SchemaRegistrySecurityOptions implements Label {
   PLAINTEXT("None (Security Protocol=PLAINTEXT)", "PLAINTEXT"),
   SSL("SSL/TLS Encryption (Security Protocol=SSL)", "SSL"),
   SSL_AUTH("SSL/TLS Encryption and Authentication (Security Protocol=SSL)", "SSL");

   private final String label;
   private final String protocol;

   private SchemaRegistrySecurityOptions(String label, String protocol) {
      this.label = label;
      this.protocol = protocol;
   }

   public String getLabel() {
      return this.label;
   }

   public String getProtocol() {
      return this.protocol;
   }

   // $FF: synthetic method
   private static SchemaRegistrySecurityOptions[] $values() {
      return new SchemaRegistrySecurityOptions[]{PLAINTEXT, SSL, SSL_AUTH};
   }
}
