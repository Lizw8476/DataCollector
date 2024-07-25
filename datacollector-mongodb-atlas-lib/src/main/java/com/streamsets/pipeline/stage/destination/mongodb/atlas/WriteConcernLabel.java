package com.streamsets.pipeline.stage.destination.mongodb.atlas;

import com.mongodb.WriteConcern;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum WriteConcernLabel implements Label {
   ACKNOWLEDGED("Acknowledged", WriteConcern.ACKNOWLEDGED),
   UNACKNOWLEDGED("Unacknowledged", WriteConcern.UNACKNOWLEDGED),
   JOURNALED("Journaled", WriteConcern.JOURNALED),
   MAJORITY("Majority", WriteConcern.MAJORITY),
   W1("W1", WriteConcern.W1),
   W2("W2", WriteConcern.W2),
   W3("W3", WriteConcern.W3);

   private final String label;
   private final WriteConcern writeConcern;

   private WriteConcernLabel(String label, WriteConcern writeConcern) {
      this.label = label;
      this.writeConcern = writeConcern;
   }

   public String getLabel() {
      return this.label;
   }

   public WriteConcern getWriteConcern() {
      return this.writeConcern;
   }

   // $FF: synthetic method
   private static WriteConcernLabel[] $values() {
      return new WriteConcernLabel[]{ACKNOWLEDGED, UNACKNOWLEDGED, JOURNALED, MAJORITY, W1, W2, W3};
   }
}
