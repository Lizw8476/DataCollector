package com.streamsets.pipeline.lib.couchbase;

public class QueryConstants {
   public static final String CAS_HEADER_ATTRIBUTE = "couchbase.cas";
   public static final String EXPIRATION_HEADER_ATTRIBUTE = "couchbase.expiration";
   public static final String FLAGS_HEADER_ATTRIBUTE = "couchbase.flags";
   public static final String DOCUMENT_ID_HEADER_ATTRIBUTE = "couchbase.document.id";
   public static final String KEYSPACE_HEADER_ATTRIBUTE = "couchbase.keyspace";
   public static final String TYPE_HEADER_ATTRIBUTE = "couchbase.type";
   public static final String BUCKET_HEADER_ATTRIBUTE = "couchbase.bucket";
   public static final String SCOPE_HEADER_ATTRIBUTE = "couchbase.scope";
   public static final String COLLECTION_HEADER_ATTRIBUTE = "couchbase.collection";
   public static final String METADATA_KEY = "METADATA";
   public static final String DOCUMENT_KEY = "DOCUMENT";
   public static final String COUNT_KEY = "COUNT";
   public static final String CONNECTION_VALIDATION_QUERY = "SELECT 1";
   public static final String LOCATION_VALIDATION_QUERY = "SELECT * FROM `%s`.`%s`.`%s` WHERE 0=1";
   public static final String SELECT_COUNT_ROWS_QUERY = "SELECT COUNT(*) AS COUNT FROM `%s`.`%s`.`%s` %s";
   public static final String SELECT_ROWS_QUERY = "SELECT document AS DOCUMENT, meta() AS METADATA FROM `%s`.`%s`.`%s` AS document %s%s LIMIT %s OFFSET %s";
   public static final String WHERE_CLAUSE = "WHERE %s ";
   public static final String AND = " AND ";
   public static final String ORDER_BY_CLAUSE = "ORDER BY %s";
   public static final String ORDER_DEFAULT = "META().id";

   private QueryConstants() {
   }
}
