package com.streamsets.pipeline.lib.mongodb.atlas.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;
import org.bson.UuidRepresentation;

@GenerateResourceBundle
public enum UuidRepresentationLabel implements Label {
   STANDARD("Standard", UuidRepresentation.STANDARD),
   C_SHARP_LEGACY("C Sharp Legacy", UuidRepresentation.C_SHARP_LEGACY),
   JAVA_LEGACY("Java Legacy", UuidRepresentation.JAVA_LEGACY),
   PYTHON_LEGACY("Python Legacy", UuidRepresentation.PYTHON_LEGACY),
   UNSPECIFIED("Unspecified", UuidRepresentation.UNSPECIFIED);

   private final String label;
   private final UuidRepresentation uuidRepresentation;

   private UuidRepresentationLabel(String label, UuidRepresentation uuidRepresentation) {
      this.label = label;
      this.uuidRepresentation = uuidRepresentation;
   }

   public String getLabel() {
      return this.label;
   }

   public UuidRepresentation getUuidRepresentation() {
      return this.uuidRepresentation;
   }

   // $FF: synthetic method
   private static UuidRepresentationLabel[] $values() {
      return new UuidRepresentationLabel[]{STANDARD, C_SHARP_LEGACY, JAVA_LEGACY, PYTHON_LEGACY, UNSPECIFIED};
   }
}
