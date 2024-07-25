package com.streamsets.pipeline.stage.teradata.destination;

import com.streamsets.pipeline.api.Label;

public enum StageLocation implements Label {
   AWS_S3("Amazon S3"),
   ADLS_GEN2("ADLS Gen2"),
   BLOB_STORAGE("Azure Blob Storage"),
   GCS("Google Cloud Storage"),
   LOCAL("Local FileSystem");

   private final String label;

   private StageLocation(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static StageLocation[] $values() {
      return new StageLocation[]{AWS_S3, ADLS_GEN2, BLOB_STORAGE, GCS, LOCAL};
   }
}
