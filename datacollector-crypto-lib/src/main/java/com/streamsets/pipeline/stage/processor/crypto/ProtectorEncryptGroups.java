package com.streamsets.pipeline.stage.processor.crypto;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum ProtectorEncryptGroups implements Label {
   PROVIDER("Key Provider");

   private String label;

   private ProtectorEncryptGroups(String name) {
      this.label = name;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static ProtectorEncryptGroups[] $values() {
      return new ProtectorEncryptGroups[]{PROVIDER};
   }
}
