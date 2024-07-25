package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum DestinationAvroSchemaSource implements Label {
   INLINE("In Pipeline Configuration"),
   HEADER("In Record Header"),
   REGISTRY("Confluent Schema Registry");

   private final String label;

   private DestinationAvroSchemaSource(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static DestinationAvroSchemaSource[] $values() {
      return new DestinationAvroSchemaSource[]{INLINE, HEADER, REGISTRY};
   }
}
