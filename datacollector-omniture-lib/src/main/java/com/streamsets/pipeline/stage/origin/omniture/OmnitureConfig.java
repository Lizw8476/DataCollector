package com.streamsets.pipeline.stage.origin.omniture;

import com.streamsets.pipeline.api.credential.CredentialValue;

public class OmnitureConfig {
   HttpClientMode httpMode = null;
   String resourceUrl = null;
   long requestTimeoutMillis = 10000L;
   int batchSize = 1;
   long maxBatchWaitTime = 10000L;
   long pollingInterval = 60000L;
   CredentialValue username;
   CredentialValue sharedSecret;
   String reportDescription;
   HttpProxyConfigBean proxySettings = null;

   public String getReportDescription() {
      return this.reportDescription;
   }

   public void setReportDescription(String reportDescription) {
      this.reportDescription = reportDescription;
   }

   public HttpClientMode getHttpMode() {
      return this.httpMode;
   }

   public void setHttpMode(HttpClientMode httpMode) {
      this.httpMode = httpMode;
   }

   public String getResourceUrl() {
      return this.resourceUrl;
   }

   public void setResourceUrl(String resourceUrl) {
      this.resourceUrl = resourceUrl;
   }

   public long getRequestTimeoutMillis() {
      return this.requestTimeoutMillis;
   }

   public void setRequestTimeoutMillis(long requestTimeoutMillis) {
      this.requestTimeoutMillis = requestTimeoutMillis;
   }

   public int getBatchSize() {
      return this.batchSize;
   }

   public void setBatchSize(int batchSize) {
      this.batchSize = batchSize;
   }

   public long getMaxBatchWaitTime() {
      return this.maxBatchWaitTime;
   }

   public void setMaxBatchWaitTime(long maxBatchWaitTime) {
      this.maxBatchWaitTime = maxBatchWaitTime;
   }

   public long getPollingInterval() {
      return this.pollingInterval;
   }

   public void setPollingInterval(long pollingInterval) {
      this.pollingInterval = pollingInterval;
   }

   public CredentialValue getUsername() {
      return this.username;
   }

   public void setUsername(CredentialValue username) {
      this.username = username;
   }

   public CredentialValue getSharedSecret() {
      return this.sharedSecret;
   }

   public void setSharedSecret(CredentialValue sharedSecret) {
      this.sharedSecret = sharedSecret;
   }

   public void setProxySettings(HttpProxyConfigBean proxySettings) {
      this.proxySettings = proxySettings;
   }

   public HttpProxyConfigBean getProxySettings() {
      return this.proxySettings;
   }
}
