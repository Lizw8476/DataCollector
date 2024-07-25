package com.streamsets.pipeline.stage.origin.datalake.gen2;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum DataLakeGen2SourceGroups implements Label {
   DATALAKE("Data Lake"),
   FILES("Files"),
   POST_PROCESSING("Post Processing"),
   DATA_FORMAT("Data Format");

   private final String label;

   private DataLakeGen2SourceGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static DataLakeGen2SourceGroups[] $values() {
      return new DataLakeGen2SourceGroups[]{DATALAKE, FILES, POST_PROCESSING, DATA_FORMAT};
   }
}
