package com.streamsets.pipeline.lib.util;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.streamsets.pipeline.config.DestinationAvroSchemaSource;
import com.streamsets.pipeline.config.OriginAvroSchemaSource;
import com.streamsets.pipeline.lib.data.DataFactory;
import com.streamsets.pipeline.lib.kafka.connection.SchemaRegistrySecurityOptions;
import com.streamsets.pipeline.service.avro.AvroServiceProvider;
import io.confluent.kafka.schemaregistry.client.CachedSchemaRegistryClient;
import io.confluent.kafka.schemaregistry.client.SchemaMetadata;
import io.confluent.kafka.schemaregistry.client.SchemaRegistryClient;
import io.confluent.kafka.schemaregistry.client.rest.exceptions.RestClientException;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import org.apache.avro.Schema;
import org.apache.commons.lang.StringUtils;

public class AvroSchemaHelper {
   public static final byte MAGIC_BYTE = 0;
   public static final byte MAGIC_BYTE_SIZE = 1;
   public static final int ID_SIZE = 4;
   private static final String KEY_PREFIX = "avro.";
   public static final String SCHEMA_SOURCE_KEY = "avro.avroSchemaSource";
   public static final String SCHEMA_REPO_URLS_KEY = "avro.schemaRegistryUrls";
   public static final String SUBJECT_KEY = "avro.subject";
   public static final String SUBJECT_DEFAULT = "";
   public static final String SCHEMA_ID_KEY = "avro.schemaId";
   public static final int SCHEMA_ID_DEFAULT = 0;
   public static final String SCHEMA_KEY = "avro.schema";
   public static final String SCHEMA_DEFAULT = "";
   public static final String SCHEMA_SKIP_AVRO_INDEXES = "avro.skipAvroIndexes";
   public static final boolean SCHEMA_DEFAULT_SKIP_AVRO_INDEXES = false;
   public static final String INCLUDE_SCHEMA_KEY = "avro.includeSchema";
   public static final boolean INCLUDE_SCHEMA_DEFAULT = true;
   public static final String REGISTER_SCHEMA_KEY = "avro.registerSchema";
   public static final boolean REGISTER_SCHEMA_DEFAULT = false;
   public static final String DEFAULT_VALUES_KEY = "avro.defaultValues";
   public static final String COMPRESSION_CODEC_KEY = "avro.compressionCodec";
   public static final String COMPRESSION_CODEC_DEFAULT = "null";
   public static final String BASIC_AUTH_USER_INFO = "avro.basicAuthUserInfo";
   public static final String BASIC_AUTH_USER_INFO_DEFAULT = "";
   public static final String SECURITY_OPTIONS = "avro.securityOptions";
   public static final String SECURITY_OPTIONS_DEFAULT = "PLAINTEXT";
   public static final String SECURITY_TRUSTSTORE_TYPE = "avro.ssl.truststore.type";
   public static final String SECURITY_TRUSTSTORE_TYPE_DEFAULT = "JKS";
   public static final String SECURITY_TRUSTSTORE_FILE = "avro.ssl.truststore.location";
   public static final String SECURITY_TRUSTSTORE_FILE_DEFAULT = "";
   public static final String SECURITY_TRUSTSTORE_PASS = "avro.ssl.truststore.password";
   public static final String SECURITY_TRUSTSTORE_PASS_DEFAULT = "";
   public static final String SECURITY_KEYSTORE_TYPE = "avro.ssl.keystore.type";
   public static final String SECURITY_KEYSTORE_TYPE_DEFAULT = "JKS";
   public static final String SECURITY_KEYSTORE_FILE = "avro.ssl.keystore.location";
   public static final String SECURITY_KEYSTORE_FILE_DEFAULT = "";
   public static final String SECURITY_KEYSTORE_PASS = "avro.ssl.keystore.password";
   public static final String SECURITY_KEYSTORE_PASS_DEFAULT = "";
   private final SchemaRegistryClient registryClient;
   private final Cache schemaIdCache;

   public AvroSchemaHelper(DataFactory.Settings settings) {
      List schemaRepoUrls = (List)settings.getConfig("avro.schemaRegistryUrls");
      Object schemaSource = settings.getConfig("avro.avroSchemaSource");
      boolean registerSchema = (Boolean)settings.getConfig("avro.registerSchema");
      boolean schemaFromRegistry = schemaSource == DestinationAvroSchemaSource.REGISTRY || schemaSource == OriginAvroSchemaSource.REGISTRY;
      if ((schemaFromRegistry || registerSchema) && !schemaRepoUrls.isEmpty()) {
         Map configs = new HashMap();
         if (settings.getConfig("avro.securityOptions") != null) {
            switch ((SchemaRegistrySecurityOptions)settings.getConfig("avro.securityOptions")) {
               case SSL_AUTH:
                  configs.put("schema.registry.ssl.keystore.type", settings.getConfig("avro.ssl.keystore.type").toString());
                  configs.put("schema.registry.ssl.keystore.location", (String)settings.getConfig("avro.ssl.keystore.location"));
                  configs.put("schema.registry.ssl.keystore.password", (String)settings.getConfig("avro.ssl.keystore.password"));
               case SSL:
                  configs.put("schema.registry.ssl.truststore.type", settings.getConfig("avro.ssl.truststore.type").toString());
                  configs.put("schema.registry.ssl.truststore.location", (String)settings.getConfig("avro.ssl.truststore.location"));
                  configs.put("schema.registry.ssl.truststore.password", (String)settings.getConfig("avro.ssl.truststore.password"));
            }
         }

         String userInfo = (String)settings.getConfig("avro.basicAuthUserInfo");
         if (userInfo != null && !userInfo.isEmpty()) {
            configs.put("basic.auth.credentials.source", "USER_INFO");
            configs.put("basic.auth.user.info", userInfo);
         }

         if (configs.isEmpty()) {
            this.registryClient = new CachedSchemaRegistryClient(schemaRepoUrls, 1000);
         } else {
            this.registryClient = new CachedSchemaRegistryClient(schemaRepoUrls, 1000, configs);
         }
      } else {
         this.registryClient = null;
      }

      this.schemaIdCache = CacheBuilder.newBuilder().maximumSize(100L).build();
   }

   public boolean hasRegistryClient() {
      return this.registryClient != null;
   }

   public Schema loadFromRegistry(String subject, int schemaId) throws SchemaRegistryException {
      try {
         return StringUtils.isEmpty(subject) ? this.loadFromRegistry(schemaId) : this.loadFromRegistry(subject);
      } catch (SchemaRegistryException var4) {
         throw new SchemaRegistryException(var4);
      }
   }

   public Schema loadFromString(String schema) {
      return AvroTypeUtilInterface.parseSchema(schema);
   }

   public int registerSchema(Schema schema, String subject) throws SchemaRegistryException {
      try {
         return (Integer)this.schemaIdCache.get(subject + schema.hashCode(), () -> {
            return this.registryClient.register(subject, schema);
         });
      } catch (ExecutionException var4) {
         throw new SchemaRegistryException(var4);
      }
   }

   public Schema loadFromRegistry(String subject) throws SchemaRegistryException {
      try {
         SchemaMetadata metadata = this.registryClient.getLatestSchemaMetadata(subject);
         return this.registryClient.getByID(metadata.getId());
      } catch (RestClientException | IOException var3) {
         throw new SchemaRegistryException(var3);
      }
   }

   public int getSchemaIdFromSubject(String subject) throws SchemaRegistryException {
      try {
         SchemaMetadata metadata = this.registryClient.getLatestSchemaMetadata(subject);
         return metadata.getId();
      } catch (RestClientException | IOException var3) {
         throw new SchemaRegistryException(var3);
      }
   }

   public Schema loadFromRegistry(int id) throws SchemaRegistryException {
      try {
         return this.registryClient.getByID(id);
      } catch (RestClientException | IOException var3) {
         throw new SchemaRegistryException(var3);
      }
   }

   public int writeSchemaId(OutputStream os, int schemaId) throws IOException {
      if (schemaId > 0) {
         os.write(0);
         os.write(ByteBuffer.allocate(4).putInt(schemaId).array());
      }

      return schemaId;
   }

   public Optional detectSchemaId(byte[] data) {
      if (data.length < 5) {
         return Optional.empty();
      } else {
         ByteBuffer wrapped = ByteBuffer.wrap(data);
         return wrapped.get() != 0 ? Optional.empty() : Optional.of(wrapped.getInt());
      }
   }

   public static Map getDefaultValues(Schema schema) throws SchemaRegistryException {
      Map defaultValues = new HashMap();

      try {
         defaultValues.putAll(AvroServiceProvider.getAvroTypeUtil(Schema.class.getPackage().getImplementationVersion()).getDefaultValuesFromSchema(schema, new HashSet()));
         return defaultValues;
      } catch (IOException var3) {
         throw new SchemaRegistryException(var3);
      }
   }
}
