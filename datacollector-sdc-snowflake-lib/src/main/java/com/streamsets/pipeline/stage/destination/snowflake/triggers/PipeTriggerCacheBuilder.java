package com.streamsets.pipeline.stage.destination.snowflake.triggers;

import java.net.URL;
import java.security.PrivateKey;
import javax.sql.DataSource;

public class PipeTriggerCacheBuilder {
   private String accountIdentifier;
   private String user;
   private PrivateKey privateKey;
   private String database;
   private String schemaName;
   private String stageDatabase;
   private String stageSchema;
   private String stage;
   private URL url;
   private String pipePrefix;
   private DataSource dataSource;
   private boolean isUpperCase;
   private String role;
   private int cacheSize;
   private String fileFormat;
   private String onErrorConfig;

   public PipeTriggerCacheBuilder setAccountIdentifier(String accountIdentifier) {
      this.accountIdentifier = accountIdentifier;
      return this;
   }

   public PipeTriggerCacheBuilder setUser(String user) {
      this.user = user;
      return this;
   }

   public PipeTriggerCacheBuilder setPrivateKey(PrivateKey privateKey) {
      this.privateKey = privateKey;
      return this;
   }

   public PipeTriggerCacheBuilder setDatabase(String database) {
      this.database = database;
      return this;
   }

   public PipeTriggerCacheBuilder setSchemaName(String schemaName) {
      this.schemaName = schemaName;
      return this;
   }

   public PipeTriggerCacheBuilder setStageDatabase(String stageDatabase) {
      this.stageDatabase = stageDatabase;
      return this;
   }

   public PipeTriggerCacheBuilder setStageSchema(String stageSchema) {
      this.stageSchema = stageSchema;
      return this;
   }

   public PipeTriggerCacheBuilder setStage(String stage) {
      this.stage = stage;
      return this;
   }

   public PipeTriggerCacheBuilder setPipePrefix(String pipePrefix) {
      this.pipePrefix = pipePrefix;
      return this;
   }

   public PipeTriggerCacheBuilder setDataSource(DataSource dataSource) {
      this.dataSource = dataSource;
      return this;
   }

   public PipeTriggerCacheBuilder setIsUpperCase(boolean isUpperCase) {
      this.isUpperCase = isUpperCase;
      return this;
   }

   public PipeTriggerCacheBuilder setUrl(URL url) {
      this.url = url;
      return this;
   }

   public PipeTriggerCacheBuilder setRole(String role) {
      this.role = role;
      return this;
   }

   public PipeTriggerCacheBuilder setCacheSize(int cacheSize) {
      this.cacheSize = cacheSize;
      return this;
   }

   public PipeTriggerCacheBuilder setFileFormat(String fileFormat) {
      this.fileFormat = fileFormat;
      return this;
   }

   public PipeTriggerCacheBuilder setOnErrorConfig(String onErrorConfig) {
      this.onErrorConfig = onErrorConfig;
      return this;
   }

   public PipeTriggerCache build() {
      return new PipeTriggerCache(this.accountIdentifier, this.user, this.role, this.privateKey, this.database, this.schemaName, this.stageDatabase, this.stageSchema, this.stage, this.url, this.pipePrefix, this.dataSource, this.isUpperCase, this.cacheSize, this.fileFormat, this.onErrorConfig);
   }
}
