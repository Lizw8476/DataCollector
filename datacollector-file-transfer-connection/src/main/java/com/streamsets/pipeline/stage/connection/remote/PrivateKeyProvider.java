package com.streamsets.pipeline.stage.connection.remote;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum PrivateKeyProvider implements Label {
   FILE("File"),
   PLAIN_TEXT("Plain-Text");

   private final String label;

   private PrivateKeyProvider(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static PrivateKeyProvider[] $values() {
      return new PrivateKeyProvider[]{FILE, PLAIN_TEXT};
   }
}
