package com.streamsets.pipeline.lib.mongodb.atlas.config;

import com.google.common.base.Joiner;
import java.util.Objects;

public enum MongoDBAtlasParameters {
   DATABASE("database"),
   COLLECTION("collection"),
   WRITE_CONCERN("writeConcern"),
   READ_PREFERENCE("readPreference"),
   APPLICATION_NAME("applicationName", MongoDBGroups.ADVANCED),
   UUID_MODE("uuidMode", MongoDBGroups.ADVANCED),
   CONNECTION_POOL_MAX_CONNECTIONS("connectionPoolMaxConnections", MongoDBGroups.ADVANCED),
   CONNECTION_POOL_MIN_CONNECTIONS("connectionPoolMinConnections", MongoDBGroups.ADVANCED),
   CONNECTION_POOL_MAX_CONNECTION_IDLE_TIME("connectionPoolMaxConnectionIdleTime", MongoDBGroups.ADVANCED),
   CONNECTION_POOL_MAX_CONNECTION_LIFE_TIME("connectionPoolMaxConnectionLifeTime", MongoDBGroups.ADVANCED),
   CONNECTION_POOL_CONNECTION_MAX_WAIT_TIME("connectionPoolConnectionMaxWaitTime", MongoDBGroups.ADVANCED),
   SOCKET_CONNECTION_TIMEOUT("socketConnectionTimeout", MongoDBGroups.ADVANCED),
   SOCKET_READ_TIMEOUT("socketReadTimeout", MongoDBGroups.ADVANCED),
   SOCKET_RECEIVE_BUFFER("socketReceiveBuffer", MongoDBGroups.ADVANCED),
   SOCKET_SEND_BUFFER("socketSendBuffer", MongoDBGroups.ADVANCED),
   SERVER_HEARTBEAT_FREQUENCY("serverHeartbeatFrequency", MongoDBGroups.ADVANCED),
   SERVER_MIN_HEARTBEAT_FREQUENCY("serverMinHeartbeatFrequency", MongoDBGroups.ADVANCED),
   CLUSTER_SERVER_SELECTION_TIMEOUT("clusterServerSelectionTimeout", MongoDBGroups.ADVANCED),
   CLUSTER_LOCAL_THRESHOLD("clusterLocalThreshold", MongoDBGroups.ADVANCED),
   CLUSTER_REQUIRED_REPLICA_SET_NAME("clusterRequiredReplicaSetName", MongoDBGroups.ADVANCED),
   IS_SINGLE_MODE("isSingleMode", MongoDBGroups.ADVANCED),
   CONNECTION_STRING("connectionString", MongoDBGroups.CONNECTION, true),
   COMPRESSION_TYPE("compressionType", MongoDBGroups.ADVANCED, true),
   TLS_MODE("tlsMode", MongoDBGroups.CONNECTION, true),
   TLS_INVALID_HOST_NAME_ALLOWED("tlsInvalidHostNameAllowed", MongoDBGroups.CONNECTION, true),
   TLS_CERTIFICATE_MODE("tlsCertificateMode", MongoDBGroups.CONNECTION, true),
   TLS_CA_EMBEDDED("tlsCAEmbedded", MongoDBGroups.CONNECTION, true),
   TLS_CA_PATH("tlsCAPath", MongoDBGroups.CONNECTION, true),
   TLS_CLIENT_CERTIFICATE_EMBEDDED("tlsClientCertificateEmbedded", MongoDBGroups.CONNECTION, true),
   TLS_CLIENT_CERTIFICATE_PATH("tlsClientCertificatePath", MongoDBGroups.CONNECTION, true),
   TLS_CLIENT_PRIVATE_KEY_EMBEDDED("tlsClientPrivateKeyEmbedded", MongoDBGroups.CONNECTION, true),
   TLS_CLIENT_PRIVATE_KEY_PATH("tlsClientPrivateKeyPath", MongoDBGroups.CONNECTION, true),
   TLS_CLIENT_PRIVATE_KEY_PASSWORD("tlsClientPrivateKeyPassword", MongoDBGroups.CONNECTION, true),
   AUTHENTICATION_MECHANISM("authenticationMechanism", MongoDBGroups.CREDENTIALS, true),
   USERNAME("username", MongoDBGroups.CREDENTIALS, true),
   PASSWORD("password", MongoDBGroups.CREDENTIALS, true),
   AUTH_SOURCE("authSource", MongoDBGroups.CREDENTIALS, true),
   UNIQUE_KEY_FIELD("uniqueKeyField"),
   IS_UPSERT("isUpsert"),
   IS_ORDERED("isOrdered"),
   OFFSET_FIELD("offsetField"),
   INITIAL_OFFSET("initialOffset"),
   BATCH_SIZE("batchSize"),
   MAX_BATCH_WAIT_TIME("maxBatchWaitTime"),
   CAPPED_CURSOR_TYPE("cappedCursorType", MongoDBGroups.ADVANCED),
   USER_FILTER("userFilter"),
   READ_CHANGES_FROM("readChangesFrom"),
   FILTER_CDC_OPERATION_TYPES("filterCDCOpTypes"),
   INITIAL_TS("initialTs"),
   INITIAL_ORDINAL("initialOrdinal"),
   INCLUDE_COLLECTIONS("includeCollections"),
   FILTER_OPLOG_OP_TYPES("filterOplogOpTypes"),
   FIELD_MAPPING("fieldMapping");

   private final String parameter;
   private final String path;
   private String group;

   private MongoDBAtlasParameters(String parameter) {
      this(parameter, MongoDBGroups.MONGODB_ATLAS, false);
   }

   private MongoDBAtlasParameters(String parameter, boolean extendedPath) {
      this(parameter, MongoDBGroups.MONGODB_ATLAS, extendedPath);
   }

   private MongoDBAtlasParameters(String parameter, MongoDBGroups group) {
      this(parameter, group, false);
   }

   private MongoDBAtlasParameters(String parameter, MongoDBGroups group, boolean extendedPath) {
      this.group = "";
      this.parameter = parameter;
      if (extendedPath) {
         this.path = Joiner.on(".").join("configBean", "connection", new Object[]{parameter});
      } else {
         this.path = Joiner.on(".").join("configBean", parameter, new Object[0]);
      }

      if (!Objects.isNull(group)) {
         this.group = group.name();
      }

   }

   public String group() {
      return this.group;
   }

   public String path() {
      return this.path;
   }

   public String toString() {
      return this.parameter;
   }

   // $FF: synthetic method
   private static MongoDBAtlasParameters[] $values() {
      return new MongoDBAtlasParameters[]{DATABASE, COLLECTION, WRITE_CONCERN, READ_PREFERENCE, APPLICATION_NAME, UUID_MODE, CONNECTION_POOL_MAX_CONNECTIONS, CONNECTION_POOL_MIN_CONNECTIONS, CONNECTION_POOL_MAX_CONNECTION_IDLE_TIME, CONNECTION_POOL_MAX_CONNECTION_LIFE_TIME, CONNECTION_POOL_CONNECTION_MAX_WAIT_TIME, SOCKET_CONNECTION_TIMEOUT, SOCKET_READ_TIMEOUT, SOCKET_RECEIVE_BUFFER, SOCKET_SEND_BUFFER, SERVER_HEARTBEAT_FREQUENCY, SERVER_MIN_HEARTBEAT_FREQUENCY, CLUSTER_SERVER_SELECTION_TIMEOUT, CLUSTER_LOCAL_THRESHOLD, CLUSTER_REQUIRED_REPLICA_SET_NAME, IS_SINGLE_MODE, CONNECTION_STRING, COMPRESSION_TYPE, TLS_MODE, TLS_INVALID_HOST_NAME_ALLOWED, TLS_CERTIFICATE_MODE, TLS_CA_EMBEDDED, TLS_CA_PATH, TLS_CLIENT_CERTIFICATE_EMBEDDED, TLS_CLIENT_CERTIFICATE_PATH, TLS_CLIENT_PRIVATE_KEY_EMBEDDED, TLS_CLIENT_PRIVATE_KEY_PATH, TLS_CLIENT_PRIVATE_KEY_PASSWORD, AUTHENTICATION_MECHANISM, USERNAME, PASSWORD, AUTH_SOURCE, UNIQUE_KEY_FIELD, IS_UPSERT, IS_ORDERED, OFFSET_FIELD, INITIAL_OFFSET, BATCH_SIZE, MAX_BATCH_WAIT_TIME, CAPPED_CURSOR_TYPE, USER_FILTER, READ_CHANGES_FROM, FILTER_CDC_OPERATION_TYPES, INITIAL_TS, INITIAL_ORDINAL, INCLUDE_COLLECTIONS, FILTER_OPLOG_OP_TYPES, FIELD_MAPPING};
   }
}
