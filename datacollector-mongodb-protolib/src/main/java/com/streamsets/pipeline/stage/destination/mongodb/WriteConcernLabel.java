package com.streamsets.pipeline.stage.destination.mongodb;

import com.mongodb.WriteConcern;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum WriteConcernLabel implements Label {
   ACKNOWLEDGED("Acknowledged", WriteConcern.ACKNOWLEDGED),
   UNACKNOWLEDGED("Unacknowledged", WriteConcern.UNACKNOWLEDGED),
   FSYNCED("FSynced", WriteConcern.FSYNCED),
   JOURNALED("Journaled", WriteConcern.JOURNALED),
   REPLICA_ACKNOWLEDGED("Replica Acknowledged", WriteConcern.REPLICA_ACKNOWLEDGED),
   NORMAL("Normal", WriteConcern.NORMAL),
   SAFE("Safe", WriteConcern.SAFE),
   MAJORITY("Majority", WriteConcern.MAJORITY),
   FSYNC_SAFE("FSync Safe", WriteConcern.FSYNC_SAFE),
   JOURNAL_SAFE("Journal Safe", WriteConcern.JOURNAL_SAFE),
   REPLICAS_SAFE("Replicas Safe", WriteConcern.REPLICAS_SAFE);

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
      return new WriteConcernLabel[]{ACKNOWLEDGED, UNACKNOWLEDGED, FSYNCED, JOURNALED, REPLICA_ACKNOWLEDGED, NORMAL, SAFE, MAJORITY, FSYNC_SAFE, JOURNAL_SAFE, REPLICAS_SAFE};
   }
}
