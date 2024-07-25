package com.streamsets.pipeline.stage.processor.fieldflattener;

import com.streamsets.pipeline.api.Label;

public enum CollisionFieldAction implements Label {
   TO_ERROR("Send record to error lane"),
   OVERRIDE("Override with new value"),
   DISCARD("Discard new value");

   String label;

   private CollisionFieldAction(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static CollisionFieldAction[] $values() {
      return new CollisionFieldAction[]{TO_ERROR, OVERRIDE, DISCARD};
   }
}
