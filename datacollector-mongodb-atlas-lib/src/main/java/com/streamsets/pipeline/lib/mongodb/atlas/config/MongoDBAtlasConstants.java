package com.streamsets.pipeline.lib.mongodb.atlas.config;

public class MongoDBAtlasConstants {
   public static final String VAR_NAME_CONFIG_BEAN = "configBean";
   public static final String VAR_NAME_CONNECTION = "connection";
   public static final String VAR_NAME_CLIENT = "mongoClient";
   public static final String VAR_NAME_DATABASE = "mongoDatabase";
   public static final String VAR_NAME_COLLECTION = "mongoCollection";
   public static final int MONGO_DEFAULT_PORT = 27017;
   public static final String MONGO_QUERY_SET_COMMAND = "$set";
   public static final String MONGO_QUERY_PUSH_COMMAND = "$push";
   public static final String MONGO_QUERY_EACH_COMMAND = "$each";
   public static final String MONGO_QUERY_FILTER_ELEMENT = "filters";
   public static final String MONGO_QUERY_ARRAY_FILTER_ELEMENT = "arrayFilters";
   public static final String MONGO_COLLECTION_DEFAULT_KEY = "_id";
   public static final String EXPRESSION_START = "${";
   public static final String SEPARATOR_RECORD_ID = "::";
   public static final String SEPARATOR_DOT = ".";
   public static final String SEPARATOR_SLASH = "/";
   public static final String SEPARATOR_COMMA = ",";
   public static final String COLON = ":";
   public static final String HDR_ATTR_MONGO_DATABASE = "mongo.database";
   public static final String HDR_ATTR_MONGO_COLLECTION = "mongo.collection";
   public static final String HDR_ATTR_MONGO_NAMESPACE = "mongo.namespace";
   public static final String PUBLIC_IP_CHECK_SITE = "http://checkip.amazonaws.com";

   private MongoDBAtlasConstants() {
   }
}
