package com.streamsets.pipeline.lib.generator.avro;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   SCHEMA_GEN_0001("Can't instantiate Schema generator class: {}"),
   SCHEMA_GEN_0002("Unsupported type: {}"),
   SCHEMA_GEN_0003("Unsupported type {} for root field."),
   SCHEMA_GEN_0004("Invalid scale or precision of value {} for field {}"),
   SCHEMA_GEN_0005("List '{}' have different schemas for items. First schema: '{}', Second schema: '{}'"),
   SCHEMA_GEN_0006("Can't generate Avro schema for empty list '{}'"),
   SCHEMA_GEN_0007("Map '{}' have different schemas for items. First schema: '{}', Second schema: '{}'"),
   SCHEMA_GEN_0008("Can't generate Avro schema for null or empty map '{}'"),
   SCHEMA_GEN_0009("Multiple default values for type: {}"),
   SCHEMA_GEN_0010("Can't generate schema for record '{}': {}"),
   SCHEMA_GEN_0011("Schema type not supported: {}");

   private final String label;

   private Errors(String label) {
      this.label = label;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.label;
   }

   // $FF: synthetic method
   private static Errors[] $values() {
      return new Errors[]{SCHEMA_GEN_0001, SCHEMA_GEN_0002, SCHEMA_GEN_0003, SCHEMA_GEN_0004, SCHEMA_GEN_0005, SCHEMA_GEN_0006, SCHEMA_GEN_0007, SCHEMA_GEN_0008, SCHEMA_GEN_0009, SCHEMA_GEN_0010, SCHEMA_GEN_0011};
   }
}
