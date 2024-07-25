package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.Label;

public enum UnknownTypeAction implements Label {
   STOP_PIPELINE("Stop pipeline"),
   CONVERT_TO_STRING("Convert to String");

   private final String label;

   private UnknownTypeAction(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static UnknownTypeAction[] $values() {
      return new UnknownTypeAction[]{STOP_PIPELINE, CONVERT_TO_STRING};
   }
}
