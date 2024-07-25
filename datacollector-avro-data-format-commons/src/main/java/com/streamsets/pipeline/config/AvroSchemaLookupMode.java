package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum AvroSchemaLookupMode implements Label {
   SUBJECT("Subject"),
   ID("Schema ID"),
   AUTO("Embedded Schema ID");

   private final String label;

   private AvroSchemaLookupMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static AvroSchemaLookupMode[] $values() {
      return new AvroSchemaLookupMode[]{SUBJECT, ID, AUTO};
   }
}
