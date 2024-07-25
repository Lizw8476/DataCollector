package com.streamsets.pipeline.stage.origin.hdfs.cluster;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   HADOOP_FS("Hadoop FS"),
   DATA_FORMAT("Data Format"),
   S3("S3");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{HADOOP_FS, DATA_FORMAT, S3};
   }
}
