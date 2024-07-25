package com.streamsets.pipeline.stage.destination.snowflake;

import com.streamsets.pipeline.api.Label;

public enum StageLocation implements Label {
   AWS_S3("Amazon S3"),
   BLOB_STORAGE("Azure Blob Storage"),
   GCS("Google Cloud Storage"),
   INTERNAL("Snowflake Internal Stages");

   private final String label;

   private StageLocation(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static StageLocation[] $values() {
      return new StageLocation[]{AWS_S3, BLOB_STORAGE, GCS, INTERNAL};
   }
}
