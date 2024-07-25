package com.streamsets.pipeline.stage.destination.datalake.gen1;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum DataLakeTargetGroups implements Label {
   DATALAKE("Data Lake"),
   OUTPUT_FILES("Output Files"),
   LATE_RECORDS("Late Records"),
   DATA_FORMAT("Data Format");

   private final String label;

   private DataLakeTargetGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static DataLakeTargetGroups[] $values() {
      return new DataLakeTargetGroups[]{DATALAKE, OUTPUT_FILES, LATE_RECORDS, DATA_FORMAT};
   }
}
