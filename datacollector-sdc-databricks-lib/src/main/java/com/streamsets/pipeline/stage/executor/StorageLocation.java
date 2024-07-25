package com.streamsets.pipeline.stage.executor;

import com.streamsets.pipeline.api.Label;

public enum StorageLocation implements Label {
   NONE("None"),
   AWS_S3("Amazon S3"),
   ADLS_GEN2("ADLS Gen2");

   private final String label;

   private StorageLocation(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static StorageLocation[] $values() {
      return new StorageLocation[]{NONE, AWS_S3, ADLS_GEN2};
   }
}
