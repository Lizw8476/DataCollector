package com.streamsets.pipeline.stage.origin.jdbc;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

public enum CommonDatabaseHeader {
   JDBC_NAMESPACE_HEADER("jdbc."),
   COLUMN_PRECISION("jdbc.%s.precision"),
   COLUMN_SCALE("jdbc.%s.scale"),
   PRIMARY_KEY_COLUMN_OLD_VALUE("jdbc.primaryKey.before.%s"),
   PRIMARY_KEY_COLUMN_NEW_VALUE("jdbc.primaryKey.after.%s"),
   PRIMARY_KEY_SPECIFICATION("jdbc.primaryKeySpecification"),
   TABLES_ATTRIBUTE("jdbc.tables"),
   PARTITION_ATTRIBUTE("jdbc.partition"),
   THREAD_NUMBER_ATTRIBUTE("jdbc.threadNumber"),
   VENDOR_ATTRIBUTE("jdbc.vendor");

   private static final long GET_CACHE_RETENTION = 30L;
   private LoadingCache cache;
   private final String template;

   private CommonDatabaseHeader(String template) {
      this.cache = CacheBuilder.newBuilder().expireAfterAccess(30L, TimeUnit.MINUTES).build(CacheLoader.from(this::build));
      this.template = template;
   }

   public String get() {
      return this.template;
   }

   public String get(String token) {
      String header = null;

      try {
         header = (String)this.cache.get(token);
      } catch (ExecutionException var4) {
         header = this.build(token);
      }

      return header;
   }

   private String build(String token) {
      return String.format(this.template, token);
   }

   // $FF: synthetic method
   private static CommonDatabaseHeader[] $values() {
      return new CommonDatabaseHeader[]{JDBC_NAMESPACE_HEADER, COLUMN_PRECISION, COLUMN_SCALE, PRIMARY_KEY_COLUMN_OLD_VALUE, PRIMARY_KEY_COLUMN_NEW_VALUE, PRIMARY_KEY_SPECIFICATION, TABLES_ATTRIBUTE, PARTITION_ATTRIBUTE, THREAD_NUMBER_ATTRIBUTE, VENDOR_ATTRIBUTE};
   }
}
