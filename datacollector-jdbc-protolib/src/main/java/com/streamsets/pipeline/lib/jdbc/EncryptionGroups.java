package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum EncryptionGroups implements Label {
   ENCRYPTION("SSL/TLS Encryption");

   private final String label;

   private EncryptionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static EncryptionGroups[] $values() {
      return new EncryptionGroups[]{ENCRYPTION};
   }
}
