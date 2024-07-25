package com.streamsets.pipeline.stage.metadata;

import com.streamsets.pipeline.api.Label;

public enum DataLakeMetadataGroups implements Label {
   DATALAKE("Data Lake"),
   TASKS("Tasks");

   private final String label;

   private DataLakeMetadataGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static DataLakeMetadataGroups[] $values() {
      return new DataLakeMetadataGroups[]{DATALAKE, TASKS};
   }
}
