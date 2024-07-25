package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum AvroCompression implements Label {
   NULL("None", "null"),
   SNAPPY("Snappy", "snappy"),
   BZIP2("Bzip2", "bzip2"),
   DEFLATE("Deflate", "deflate");

   private final String label;
   private final String codecName;

   private AvroCompression(String label, String codecName) {
      this.label = label;
      this.codecName = codecName;
   }

   public String getLabel() {
      return this.label;
   }

   public String getCodecName() {
      return this.codecName;
   }

   // $FF: synthetic method
   private static AvroCompression[] $values() {
      return new AvroCompression[]{NULL, SNAPPY, BZIP2, DEFLATE};
   }
}
