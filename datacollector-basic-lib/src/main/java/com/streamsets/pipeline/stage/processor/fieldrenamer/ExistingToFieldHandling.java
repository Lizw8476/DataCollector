package com.streamsets.pipeline.stage.processor.fieldrenamer;

import com.streamsets.pipeline.api.Label;

public enum ExistingToFieldHandling implements Label {
   REPLACE("REPLACE"),
   APPEND_NUMBERS("APPEND_NUMBERS"),
   CONTINUE("CONTINUE"),
   TO_ERROR("Send to Error");

   private String name;

   private ExistingToFieldHandling(String name) {
      this.name = name;
   }

   public String getLabel() {
      return this.name;
   }

   // $FF: synthetic method
   private static ExistingToFieldHandling[] $values() {
      return new ExistingToFieldHandling[]{REPLACE, APPEND_NUMBERS, CONTINUE, TO_ERROR};
   }
}
