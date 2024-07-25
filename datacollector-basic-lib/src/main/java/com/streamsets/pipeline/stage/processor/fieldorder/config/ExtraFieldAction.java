package com.streamsets.pipeline.stage.processor.fieldorder.config;

import com.streamsets.pipeline.api.Label;

public enum ExtraFieldAction implements Label {
   TO_ERROR("Send record to error"),
   DISCARD("Discard all extra fields");

   String label;

   private ExtraFieldAction(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static ExtraFieldAction[] $values() {
      return new ExtraFieldAction[]{TO_ERROR, DISCARD};
   }
}
