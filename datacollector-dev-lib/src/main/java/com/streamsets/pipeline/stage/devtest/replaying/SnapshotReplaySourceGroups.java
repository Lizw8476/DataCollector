package com.streamsets.pipeline.stage.devtest.replaying;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum SnapshotReplaySourceGroups implements Label {
   REPLAY("Replay Data");

   private final String label;

   private SnapshotReplaySourceGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static SnapshotReplaySourceGroups[] $values() {
      return new SnapshotReplaySourceGroups[]{REPLAY};
   }
}
