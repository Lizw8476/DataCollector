package com.streamsets.pipeline.lib.connection.snowflake.internal;

import com.streamsets.pipeline.api.Label;

public enum SourceCompressionFormat implements Label {
   NONE("None"),
   GZIP("GZIP");

   private final String label;

   private SourceCompressionFormat(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static SourceCompressionFormat[] $values() {
      return new SourceCompressionFormat[]{NONE, GZIP};
   }
}
