package com.streamsets.pipeline.stage.destination.kudu;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum ConsistencyMode implements Label {
   CLIENT_PROPAGATED("Client Propagated"),
   COMMIT_WAIT("Commit Wait");

   private String label;

   private ConsistencyMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static ConsistencyMode[] $values() {
      return new ConsistencyMode[]{CLIENT_PROPAGATED, COMMIT_WAIT};
   }
}
