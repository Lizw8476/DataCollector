package com.streamsets.pipeline.lib.kafka;

public class KafkaConstants {
   public static final String BOOTSTRAP_SERVERS = "bootstrap.servers";
   public static final String GROUP_ID = "group.id";
   public static final String KEY_DESERIALIZER_CLASS_CONFIG = "key.deserializer";
   public static final String VALUE_DESERIALIZER_CLASS_CONFIG = "value.deserializer";
   public static final String KEY_SERIALIZER_CLASS_CONFIG = "key.serializer";
   public static final String VALUE_SERIALIZER_CLASS_CONFIG = "value.serializer";
   public static final String CONFLUENT_SCHEMA_REGISTRY_URL_CONFIG = "schema.registry.url";
   public static final String BASIC_AUTH_CREDENTIAL_SOURCE = "basic.auth.credentials.source";
   public static final String BASIC_AUTH_USER_INFO = "basic.auth.user.info";
   public static final String USER_INFO = "USER_INFO";
   public static final String AUTO_OFFSET_RESET_CONFIG = "auto.offset.reset";
   public static final String AUTO_OFFSET_RESET_PREVIEW_VALUE = "earliest";
   public static final String AUTO_COMMIT_OFFEST = "enable.auto.commit";
   public static final String METADATA_MAX_AGE = "metadata.max.age.ms";
}
