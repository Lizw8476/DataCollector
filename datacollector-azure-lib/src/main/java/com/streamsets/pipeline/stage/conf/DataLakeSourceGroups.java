package com.streamsets.pipeline.stage.conf;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum DataLakeSourceGroups implements Label {
   DATALAKE("Data Lake"),
   FILES("Files"),
   POST_PROCESSING("Post Processing"),
   DATA_FORMAT("Data Format");

   private final String label;

   private DataLakeSourceGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static DataLakeSourceGroups[] $values() {
      return new DataLakeSourceGroups[]{DATALAKE, FILES, POST_PROCESSING, DATA_FORMAT};
   }
}
