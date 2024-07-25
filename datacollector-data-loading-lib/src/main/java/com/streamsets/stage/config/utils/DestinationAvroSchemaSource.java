package com.streamsets.stage.config.utils;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum DestinationAvroSchemaSource implements Label {
   INLINE("In Pipeline Configuration"),
   HEADER("In Record Header"),
   INFER("Infer from records");

   private final String label;

   private DestinationAvroSchemaSource(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static DestinationAvroSchemaSource[] $values() {
      return new DestinationAvroSchemaSource[]{INLINE, HEADER, INFER};
   }
}
