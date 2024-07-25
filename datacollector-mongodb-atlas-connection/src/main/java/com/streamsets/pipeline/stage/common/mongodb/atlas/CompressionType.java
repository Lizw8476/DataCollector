package com.streamsets.pipeline.stage.common.mongodb.atlas;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum CompressionType implements Label {
   NONE("None"),
   SNAPPY("Snappy"),
   ZLIB("ZLib"),
   ZSTANDARD("ZStandard");

   private final String label;

   private CompressionType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static CompressionType[] $values() {
      return new CompressionType[]{NONE, SNAPPY, ZLIB, ZSTANDARD};
   }
}
