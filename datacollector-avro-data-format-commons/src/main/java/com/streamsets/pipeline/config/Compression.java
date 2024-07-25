package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Compression implements Label {
   NONE("None"),
   COMPRESSED_FILE("Compressed File"),
   ARCHIVE("Archive"),
   COMPRESSED_ARCHIVE("Compressed Archive");

   private final String label;

   private Compression(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Compression[] $values() {
      return new Compression[]{NONE, COMPRESSED_FILE, ARCHIVE, COMPRESSED_ARCHIVE};
   }
}
