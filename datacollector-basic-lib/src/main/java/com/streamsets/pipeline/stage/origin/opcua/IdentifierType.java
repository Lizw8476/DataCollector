package com.streamsets.pipeline.stage.origin.opcua;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum IdentifierType implements Label {
   NUMERIC("Numeric"),
   STRING("String"),
   UUID("UUID"),
   OPAQUE("Opaque");

   private final String label;

   private IdentifierType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static IdentifierType[] $values() {
      return new IdentifierType[]{NUMERIC, STRING, UUID, OPAQUE};
   }
}
