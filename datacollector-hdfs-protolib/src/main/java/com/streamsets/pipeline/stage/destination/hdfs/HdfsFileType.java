package com.streamsets.pipeline.stage.destination.hdfs;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum HdfsFileType implements Label {
   TEXT("Text files"),
   SEQUENCE_FILE("Sequence files"),
   WHOLE_FILE("Whole File");

   private String label;

   private HdfsFileType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static HdfsFileType[] $values() {
      return new HdfsFileType[]{TEXT, SEQUENCE_FILE, WHOLE_FILE};
   }
}
