package com.streamsets.pipeline.stage.webclient.common.domain;

import com.streamsets.pipeline.api.Label;

public enum KeyStoreManagement implements Label {
   AUTOMATIC("Automatic (for most HTTP and HTTPS requests)", "PLAINTEXT"),
   MANUAL("Manual(for manually configured HTTPS requests)", "SSL");

   private final String label;
   private final String protocol;

   private KeyStoreManagement(String label, String protocol) {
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
   private static KeyStoreManagement[] $values() {
      return new KeyStoreManagement[]{AUTOMATIC, MANUAL};
   }
}
