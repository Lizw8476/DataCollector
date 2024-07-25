package com.streamsets.pipeline.stage.bigquery.enterprise.destination;

import com.streamsets.pipeline.api.Label;

public enum StageLocation implements Label {
   GCS("Google Cloud Storage");

   private final String label;

   private StageLocation(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static StageLocation[] $values() {
      return new StageLocation[]{GCS};
   }
}
