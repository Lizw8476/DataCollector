package com.streamsets.pipeline.stage.processor.hive;

import com.streamsets.pipeline.api.Label;

public enum HiveMetadataOutputStreams implements Label {
   DATA("Data"),
   METADATA("Metadata");

   private final String label;

   private HiveMetadataOutputStreams(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static HiveMetadataOutputStreams[] $values() {
      return new HiveMetadataOutputStreams[]{DATA, METADATA};
   }
}
