package com.streamsets.pipeline.solr.api;

public class TargetFactorySettings {
   private String instanceType;
   private String solrURI;
   private String zookeeperConnect;
   private String defaultCollection;
   private boolean kerberosAuth;
   private boolean skipValidation;
   private final boolean waitFlush;
   private final boolean waitSearcher;
   private final boolean softCommit;
   private boolean ignoreOptionalFields;
   private final int connectionTimeout;
   private final int socketTimeout;

   public TargetFactorySettings(String instanceType, String solrURI, String zookeeperConnect, String defaultCollection, boolean kerberosAuth, boolean skipValidation, boolean waitFlush, boolean waitSearcher, boolean softCommit, boolean ignoreOptionalFields, int connectionTimeout, int socketTimeout) {
      this.instanceType = instanceType;
      this.solrURI = solrURI;
      this.zookeeperConnect = zookeeperConnect;
      this.defaultCollection = defaultCollection;
      this.kerberosAuth = kerberosAuth;
      this.skipValidation = skipValidation;
      this.waitFlush = waitFlush;
      this.waitSearcher = waitSearcher;
      this.softCommit = softCommit;
      this.ignoreOptionalFields = ignoreOptionalFields;
      this.connectionTimeout = connectionTimeout;
      this.socketTimeout = socketTimeout;
   }

   public String getInstanceType() {
      return this.instanceType;
   }

   public String getSolrURI() {
      return this.solrURI;
   }

   public String getZookeeperConnect() {
      return this.zookeeperConnect;
   }

   public String getDefaultCollection() {
      return this.defaultCollection;
   }

   public boolean getKerberosAuth() {
      return this.kerberosAuth;
   }

   public boolean getSkipValidation() {
      return this.skipValidation;
   }

   public boolean isWaitFlush() {
      return this.waitFlush;
   }

   public boolean isWaitSearcher() {
      return this.waitSearcher;
   }

   public boolean isSoftCommit() {
      return this.softCommit;
   }

   public boolean getIgnoreOptionalFields() {
      return this.ignoreOptionalFields;
   }

   public int getConnectionTimeout() {
      return this.connectionTimeout;
   }

   public int getSocketTimeout() {
      return this.socketTimeout;
   }
}
