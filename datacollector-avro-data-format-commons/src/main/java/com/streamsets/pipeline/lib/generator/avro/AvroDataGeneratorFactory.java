package com.streamsets.pipeline.lib.generator.avro;

import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.DestinationAvroSchemaSource;
import com.streamsets.pipeline.lib.data.DataFactory;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.lib.util.AvroSchemaHelper;
import com.streamsets.pipeline.lib.util.SchemaRegistryException;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.apache.avro.Schema;

public class AvroDataGeneratorFactory extends DataGeneratorFactory {
   public static final Map CONFIGS;
   private static final DestinationAvroSchemaSource SCHEMA_SOURCE_DEFAULT;
   public static final Set MODES;
   private final AvroSchemaHelper schemaHelper;
   private final String schemaSubject;
   private final DestinationAvroSchemaSource schemaSource;
   private final boolean includeSchema;
   private final String compressionCodec;
   private Schema schema;
   private Map defaultValuesFromSchema;
   private int schemaId = 0;

   public AvroDataGeneratorFactory(DataFactory.Settings settings) throws SchemaRegistryException {
      super(settings);
      this.schemaHelper = new AvroSchemaHelper(settings);
      this.includeSchema = (Boolean)settings.getConfig("avro.includeSchema");
      this.schemaSource = (DestinationAvroSchemaSource)settings.getConfig("avro.avroSchemaSource");
      this.defaultValuesFromSchema = (Map)settings.getConfig("avro.defaultValues");
      this.schemaId = (Integer)settings.getConfig("avro.schemaId");
      this.schemaSubject = (String)settings.getConfig("avro.subject");
      switch (this.schemaSource) {
         case HEADER:
            this.schema = null;
            break;
         case REGISTRY:
            this.initFromRegistry(this.schemaSubject);
            break;
         case INLINE:
            this.initFromInline(settings, this.schemaSubject);
            break;
         default:
            throw new UnsupportedOperationException("Unsupported Avro Schema source: " + this.schemaSource.getLabel());
      }

      this.compressionCodec = (String)settings.getConfig("avro.compressionCodec");
   }

   private void initFromInline(DataFactory.Settings settings, String subject) throws SchemaRegistryException {
      this.schema = this.schemaHelper.loadFromString((String)settings.getConfig("avro.schema"));
      if (this.schemaHelper.hasRegistryClient()) {
         this.schemaId = this.schemaHelper.registerSchema(this.schema, subject);
      }

      Utils.checkNotNull(this.schema, "Avro Schema");
   }

   private void initFromRegistry(String subject) throws SchemaRegistryException {
      this.schema = this.schemaHelper.loadFromRegistry(subject, this.schemaId);
      this.defaultValuesFromSchema = AvroSchemaHelper.getDefaultValues(this.schema);
      if (!subject.isEmpty()) {
         this.schemaId = this.schemaHelper.getSchemaIdFromSubject(subject);
      }

   }

   public DataGenerator getGenerator(OutputStream os) throws IOException {
      boolean schemaInHeader = this.schemaSource == DestinationAvroSchemaSource.HEADER;
      Object dataGenerator;
      if (this.includeSchema) {
         dataGenerator = new AvroDataOutputStreamGenerator(schemaInHeader, os, this.compressionCodec, this.schema, this.defaultValuesFromSchema, this.schemaSubject, this.schemaHelper, this.schemaId);
      } else {
         dataGenerator = new AvroMessageGenerator(schemaInHeader, os, this.schema, this.defaultValuesFromSchema, this.schemaSubject, this.schemaHelper, this.schemaId);
      }

      return (DataGenerator)dataGenerator;
   }

   static {
      SCHEMA_SOURCE_DEFAULT = DestinationAvroSchemaSource.INLINE;
      Map configs = new HashMap();
      configs.put("avro.schema", "");
      configs.put("avro.avroSchemaSource", SCHEMA_SOURCE_DEFAULT);
      configs.put("avro.schemaId", 0);
      configs.put("avro.subject", "");
      configs.put("avro.schemaRegistryUrls", new ArrayList());
      configs.put("avro.includeSchema", true);
      configs.put("avro.defaultValues", new HashMap());
      configs.put("avro.compressionCodec", "null");
      configs.put("avro.registerSchema", false);
      configs.put("avro.basicAuthUserInfo", "");
      CONFIGS = Collections.unmodifiableMap(configs);
      MODES = ImmutableSet.of();
   }
}
