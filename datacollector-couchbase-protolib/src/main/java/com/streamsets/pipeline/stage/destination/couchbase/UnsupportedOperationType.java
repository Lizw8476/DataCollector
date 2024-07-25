package com.streamsets.pipeline.stage.destination.couchbase;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum UnsupportedOperationType implements Label {
   DISCARD("Discard"),
   TOERROR("Send to Error"),
   DEFAULT("Use Default Operation");

   private final String label;

   private UnsupportedOperationType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static UnsupportedOperationType[] $values() {
      return new UnsupportedOperationType[]{DISCARD, TOERROR, DEFAULT};
   }
}
