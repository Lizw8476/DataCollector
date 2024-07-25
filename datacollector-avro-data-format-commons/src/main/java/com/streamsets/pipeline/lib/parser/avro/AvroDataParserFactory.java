package com.streamsets.pipeline.lib.parser.avro;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.OriginAvroSchemaSource;
import com.streamsets.pipeline.lib.data.DataFactory;
import com.streamsets.pipeline.lib.kafka.connection.KeystoreTypes;
import com.streamsets.pipeline.lib.kafka.connection.SchemaRegistrySecurityOptions;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.lib.parser.Errors;
import com.streamsets.pipeline.lib.util.AvroSchemaHelper;
import com.streamsets.pipeline.lib.util.SchemaRegistryException;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import org.apache.avro.Schema;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang.StringUtils;

public class AvroDataParserFactory extends DataParserFactory {
   public static final Map CONFIGS;
   private static final OriginAvroSchemaSource SCHEMA_SOURCE_DEFAULT;
   public static final Set MODES;
   private final OriginAvroSchemaSource schemaSource;
   private final AvroSchemaHelper schemaHelper;
   private Schema schema;
   LoadingCache schemas;
   private final boolean skipAvroUnionIndexes;

   public AvroDataParserFactory(DataFactory.Settings settings) throws SchemaRegistryException {
      super(settings);
      this.schemaHelper = new AvroSchemaHelper(settings);
      this.schemaSource = (OriginAvroSchemaSource)settings.getConfig("avro.avroSchemaSource");
      int schemaId = (Integer)settings.getConfig("avro.schemaId");
      String subject = (String)settings.getConfig("avro.subject");
      this.skipAvroUnionIndexes = (Boolean)settings.getConfig("avro.skipAvroIndexes");
      this.schemas = CacheBuilder.newBuilder().maximumSize(100L).build(new CacheLoader<Integer, Schema>() {
         public Schema load(Integer schemaId) throws Exception {
            return AvroDataParserFactory.this.schemaHelper.loadFromRegistry(schemaId);
         }
      });
      switch (this.schemaSource) {
         case REGISTRY:
            if (schemaId > 0 || !StringUtils.isEmpty(subject)) {
               this.schema = this.schemaHelper.loadFromRegistry(subject, schemaId);
            }
            break;
         case INLINE:
            this.schema = this.schemaHelper.loadFromString((String)settings.getConfig("avro.schema"));
            if (this.schemaHelper.hasRegistryClient()) {
               this.schemaHelper.registerSchema(this.schema, subject);
            }

            Utils.checkNotNull(this.schema, "Avro Schema");
         case SOURCE:
            break;
         default:
            throw new UnsupportedOperationException("Unsupported Avro Schema source: " + this.schemaSource.getLabel());
      }

   }

   public DataParser getParser(String id, InputStream is, String offset) throws DataParserException {
      if (is instanceof ByteArrayInputStream) {
         try {
            return this.getParser(id, IOUtils.toByteArray(is));
         } catch (IOException var5) {
            throw new DataParserException(Errors.DATA_PARSER_05, new Object[]{var5.getClass().getSimpleName(), var5.getMessage(), var5});
         }
      } else {
         try {
            return new AvroDataStreamParser(this.getSettings().getContext(), this.schema, id, is, Long.parseLong(offset), this.getSettings().getOverRunLimit(), this.skipAvroUnionIndexes);
         } catch (IOException var6) {
            throw new DataParserException(Errors.DATA_PARSER_01, new Object[]{var6.toString(), var6});
         }
      }
   }

   public DataParser getParser(String id, Reader reader, long offset) throws DataParserException {
      throw new UnsupportedOperationException();
   }

   public DataParser getParser(String id, byte[] data) throws DataParserException {
      if (this.schemaSource == OriginAvroSchemaSource.REGISTRY) {
         Optional detectedSchemaId = this.schemaHelper.detectSchemaId(data);
         Schema recordSchema = this.schema;

         try {
            byte[] remaining;
            if (detectedSchemaId.isPresent()) {
               recordSchema = (Schema)this.schemas.get((Integer)detectedSchemaId.get());
               remaining = Arrays.copyOfRange(data, 5, data.length);
            } else {
               remaining = data;
            }

            return new AvroMessageParser(this.getSettings().getContext(), recordSchema, remaining, id, this.schemaSource, this.skipAvroUnionIndexes);
         } catch (ExecutionException | IOException var7) {
            throw new DataParserException(Errors.DATA_PARSER_03, new Object[]{var7.toString(), var7});
         }
      } else {
         try {
            return new AvroMessageParser(this.getSettings().getContext(), this.schema, data, id, this.schemaSource, this.skipAvroUnionIndexes);
         } catch (IOException var8) {
            throw new DataParserException(Errors.DATA_PARSER_01, new Object[]{var8.toString(), var8});
         }
      }
   }

   public DataParser getParser(File file, String fileOffset) throws DataParserException {
      try {
         return new AvroDataFileParser(this.getSettings().getContext(), this.schema, file, fileOffset, this.getSettings().getOverRunLimit(), this.skipAvroUnionIndexes);
      } catch (IOException var4) {
         throw new DataParserException(Errors.DATA_PARSER_01, new Object[]{var4.toString(), var4});
      }
   }

   static {
      SCHEMA_SOURCE_DEFAULT = OriginAvroSchemaSource.INLINE;
      Map configs = new HashMap();
      configs.put("avro.schema", "");
      configs.put("avro.avroSchemaSource", SCHEMA_SOURCE_DEFAULT);
      configs.put("avro.schemaId", 0);
      configs.put("avro.subject", "");
      configs.put("avro.schemaRegistryUrls", new ArrayList());
      configs.put("avro.registerSchema", false);
      configs.put("avro.skipAvroIndexes", false);
      configs.put("avro.basicAuthUserInfo", "");
      configs.put("avro.securityOptions", SchemaRegistrySecurityOptions.valueOf("PLAINTEXT"));
      configs.put("avro.ssl.truststore.type", KeystoreTypes.valueOf("JKS"));
      configs.put("avro.ssl.truststore.location", "");
      configs.put("avro.ssl.truststore.password", "");
      configs.put("avro.ssl.keystore.type", KeystoreTypes.valueOf("JKS"));
      configs.put("avro.ssl.keystore.location", "");
      configs.put("avro.ssl.keystore.password", "");
      CONFIGS = Collections.unmodifiableMap(configs);
      MODES = ImmutableSet.of();
   }
}
