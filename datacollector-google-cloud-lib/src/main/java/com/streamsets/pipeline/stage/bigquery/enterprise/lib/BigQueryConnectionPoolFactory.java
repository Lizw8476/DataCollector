package com.streamsets.pipeline.stage.bigquery.enterprise.lib;

import com.google.api.gax.core.CredentialsProvider;
import com.google.cloud.bigquery.BigQuery;
import com.streamsets.pipeline.stage.bigquery.enterprise.configuration.BigQueryProxyConfig;
import org.apache.commons.pool2.PooledObject;
import org.apache.commons.pool2.PooledObjectFactory;
import org.apache.commons.pool2.impl.DefaultPooledObject;

public class BigQueryConnectionPoolFactory implements PooledObjectFactory {
   String projectId;
   CredentialsProvider credentialsProvider;
   BigQueryProxyConfig bigQueryProxyConfig;

   public BigQueryConnectionPoolFactory(String projectId, CredentialsProvider credentialsProvider, BigQueryProxyConfig bigQueryProxyConfig) {
      this.projectId = projectId;
      this.credentialsProvider = credentialsProvider;
      this.bigQueryProxyConfig = bigQueryProxyConfig;
   }

   public PooledObject makeObject() throws Exception {
      BigQuery bigQueryService = BigQueryStagesCommon.getBigQueryService(this.projectId, this.credentialsProvider.getCredentials(), this.bigQueryProxyConfig);
      return new DefaultPooledObject(bigQueryService);
   }

   public void destroyObject(PooledObject pooledObject) {
   }

   public boolean validateObject(PooledObject pooledObject) {
      return true;
   }

   public void activateObject(PooledObject pooledObject) {
   }

   public void passivateObject(PooledObject pooledObject) {
   }
}
