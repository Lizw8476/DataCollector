package com.streamsets.pipeline.lib.generator.avro;

import java.util.Map;

public class AvroSchemaGeneratorConfig {
   private final String schemaName;
   private final String avroDoc;
   private final String avroNamespace;
   private final boolean nullableFields;
   private final boolean expandTypes;
   private final String precisionAttribute;
   private final int defaultPrecision;
   private final String scaleAttribute;
   private final int defaultScale;
   private final boolean defaultNullable;
   private final Map defaultValuesForTypes;

   public String getSchemaName() {
      return this.schemaName;
   }

   public String getAvroDoc() {
      return this.avroDoc;
   }

   public String getAvroNamespace() {
      return this.avroNamespace;
   }

   public boolean isNullableFields() {
      return this.nullableFields;
   }

   public boolean isExpandTypes() {
      return this.expandTypes;
   }

   public String getPrecisionAttribute() {
      return this.precisionAttribute;
   }

   public int getDefaultPrecision() {
      return this.defaultPrecision;
   }

   public String getScaleAttribute() {
      return this.scaleAttribute;
   }

   public int getDefaultScale() {
      return this.defaultScale;
   }

   public boolean isDefaultNullable() {
      return this.defaultNullable;
   }

   public Map getDefaultValuesForTypes() {
      return this.defaultValuesForTypes;
   }

   public AvroSchemaGeneratorConfig(String schemaName, String avroDoc, String avroNamespace, boolean nullableFields, boolean expandTypes, String precisionAttribute, int defaultPrecision, String scaleAttribute, int defaultScale, boolean defaultNullable, Map defaultValuesForTypes) {
      this.schemaName = schemaName;
      this.avroDoc = avroDoc;
      this.avroNamespace = avroNamespace;
      this.nullableFields = nullableFields;
      this.expandTypes = expandTypes;
      this.precisionAttribute = precisionAttribute;
      this.defaultPrecision = defaultPrecision;
      this.scaleAttribute = scaleAttribute;
      this.defaultScale = defaultScale;
      this.defaultNullable = defaultNullable;
      this.defaultValuesForTypes = defaultValuesForTypes;
   }
}
