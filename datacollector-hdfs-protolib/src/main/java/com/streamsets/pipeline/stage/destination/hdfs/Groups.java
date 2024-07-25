package com.streamsets.pipeline.stage.destination.hdfs;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   HADOOP_FS("Connection"),
   OUTPUT_FILES("Output Files"),
   LATE_RECORDS("Late Records"),
   DATA_FORMAT("Data Format");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{HADOOP_FS, OUTPUT_FILES, LATE_RECORDS, DATA_FORMAT};
   }
}
