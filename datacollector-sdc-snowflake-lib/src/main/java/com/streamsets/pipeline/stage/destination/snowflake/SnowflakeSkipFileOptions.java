package com.streamsets.pipeline.stage.destination.snowflake;

import com.streamsets.pipeline.api.Label;

public enum SnowflakeSkipFileOptions implements Label {
   FIRST("First"),
   NUMBER("Number"),
   PERCENTAGE("Percentage");

   private final String label;

   private SnowflakeSkipFileOptions(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static SnowflakeSkipFileOptions[] $values() {
      return new SnowflakeSkipFileOptions[]{FIRST, NUMBER, PERCENTAGE};
   }
}
