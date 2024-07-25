package com.streamsets.pipeline.stage.origin.kafka;

import com.streamsets.pipeline.api.Label;

public enum KeyCaptureMode implements Label {
   NONE("None"),
   RECORD_HEADER("Record Header"),
   RECORD_FIELD("Record Field"),
   RECORD_HEADER_AND_FIELD("Record Header and Field");

   private final String label;

   private KeyCaptureMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static KeyCaptureMode[] $values() {
      return new KeyCaptureMode[]{NONE, RECORD_HEADER, RECORD_FIELD, RECORD_HEADER_AND_FIELD};
   }
}
