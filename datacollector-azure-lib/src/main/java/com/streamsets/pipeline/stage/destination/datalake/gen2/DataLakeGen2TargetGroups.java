package com.streamsets.pipeline.stage.destination.datalake.gen2;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum DataLakeGen2TargetGroups implements Label {
   DATALAKE("Data Lake"),
   OUTPUT_FILES("Output Files"),
   LATE_RECORDS("Late Records"),
   DATA_FORMAT("Data Format");

   private final String label;

   private DataLakeGen2TargetGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static DataLakeGen2TargetGroups[] $values() {
      return new DataLakeGen2TargetGroups[]{DATALAKE, OUTPUT_FILES, LATE_RECORDS, DATA_FORMAT};
   }
}
