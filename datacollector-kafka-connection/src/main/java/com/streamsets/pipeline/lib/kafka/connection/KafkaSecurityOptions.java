package com.streamsets.pipeline.lib.kafka.connection;

import com.streamsets.pipeline.api.Label;

public enum KafkaSecurityOptions implements Label {
   PLAINTEXT("None (Security Protocol=PLAINTEXT)", "PLAINTEXT"),
   SSL("SSL/TLS Encryption (Security Protocol=SSL)", "SSL"),
   SSL_AUTH("SSL/TLS Encryption and Authentication (Security Protocol=SSL)", "SSL"),
   SASL_PLAINTEXT("SASL Authentication (Security Protocol=SASL_PLAINTEXT)", "SASL_PLAINTEXT"),
   SASL_SSL("SASL Authentication on SSL/TLS (Security Protocol=SASL_SSL)", "SASL_SSL"),
   CUSTOM("Custom Authentication (Security Protocol=CUSTOM)", "CUSTOM");

   private final String label;
   private final String protocol;

   private KafkaSecurityOptions(String label, String protocol) {
      this.label = label;
      this.protocol = protocol;
   }

   public String getLabel() {
      return this.label;
   }

   public String getProtocol() {
      return this.protocol;
   }

   public boolean isOneOf(KafkaSecurityOptions... options) {
      if (options == null) {
         return false;
      } else {
         KafkaSecurityOptions[] var2 = options;
         int var3 = options.length;

         for(int var4 = 0; var4 < var3; ++var4) {
            KafkaSecurityOptions op = var2[var4];
            if (this == op) {
               return true;
            }
         }

         return false;
      }
   }

   // $FF: synthetic method
   private static KafkaSecurityOptions[] $values() {
      return new KafkaSecurityOptions[]{PLAINTEXT, SSL, SSL_AUTH, SASL_PLAINTEXT, SASL_SSL, CUSTOM};
   }
}
