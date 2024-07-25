package com.streamsets.pipeline.stage.processor.fieldreplacer;

import com.streamsets.pipeline.api.Label;

public enum NonExistingFieldHandling implements Label {
   ADD_FIELD("Add New Field"),
   CONTINUE("Ignore New Field"),
   TO_ERROR("Send to Error");

   private String name;

   private NonExistingFieldHandling(String name) {
      this.name = name;
   }

   public String getLabel() {
      return this.name;
   }

   // $FF: synthetic method
   private static NonExistingFieldHandling[] $values() {
      return new NonExistingFieldHandling[]{ADD_FIELD, CONTINUE, TO_ERROR};
   }
}
