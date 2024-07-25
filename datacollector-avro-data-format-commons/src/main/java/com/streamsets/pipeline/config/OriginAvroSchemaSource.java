package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum OriginAvroSchemaSource implements Label {
   SOURCE("Message/Data Includes Schema"),
   INLINE("In Pipeline Configuration"),
   REGISTRY("Confluent Schema Registry");

   private final String label;

   private OriginAvroSchemaSource(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static OriginAvroSchemaSource[] $values() {
      return new OriginAvroSchemaSource[]{SOURCE, INLINE, REGISTRY};
   }
}
