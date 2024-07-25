package com.streamsets.pipeline.stage.pubsub.destination;

import com.streamsets.pipeline.api.Label;

public enum LimitExceededBehaviour implements Label {
   THROW_EXCEPTION("Throw Exception"),
   BLOCK("Block"),
   IGNORE("Ignore");

   private final String label;

   private LimitExceededBehaviour(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static LimitExceededBehaviour[] $values() {
      return new LimitExceededBehaviour[]{THROW_EXCEPTION, BLOCK, IGNORE};
   }
}
