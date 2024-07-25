package com.streamsets.pipeline.stage.processor.fieldorder.config;

import com.streamsets.pipeline.api.Label;

public enum MissingFieldAction implements Label {
   TO_ERROR("Send record to error"),
   USE_DEFAULT("Use default value");

   String label;

   private MissingFieldAction(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static MissingFieldAction[] $values() {
      return new MissingFieldAction[]{TO_ERROR, USE_DEFAULT};
   }
}
