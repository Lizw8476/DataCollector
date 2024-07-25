package com.streamsets.pipeline.stage.metadata.gen2;

import com.streamsets.pipeline.api.Label;

public enum DataLakeGen2MetadataGroups implements Label {
   DATALAKE("Data Lake"),
   TASKS("Tasks");

   private final String label;

   private DataLakeGen2MetadataGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static DataLakeGen2MetadataGroups[] $values() {
      return new DataLakeGen2MetadataGroups[]{DATALAKE, TASKS};
   }
}
