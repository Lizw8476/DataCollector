package com.streamsets.pipeline.stage.processor.crypto;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum EncryptionMode implements Label {
   ENCRYPT("Encrypt"),
   DECRYPT("Decrypt");

   private final String label;

   private EncryptionMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static EncryptionMode[] $values() {
      return new EncryptionMode[]{ENCRYPT, DECRYPT};
   }
}
