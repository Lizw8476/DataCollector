package com.streamsets.pipeline.stage.origin.restservice;

import com.streamsets.pipeline.api.gateway.GatewayInfo;

public class RestServiceGatewayInfo implements GatewayInfo {
   private final String pipelineId;
   private final String serviceName;
   private final boolean needGatewayAuth;
   private final String secret;
   private String serviceUrl;

   public RestServiceGatewayInfo(String pipelineId, String serviceName, boolean needGatewayAuth, String secret) {
      this.pipelineId = pipelineId;
      this.serviceName = serviceName;
      this.needGatewayAuth = needGatewayAuth;
      this.secret = secret;
   }

   public String getPipelineId() {
      return this.pipelineId;
   }

   public String getServiceName() {
      return this.serviceName;
   }

   public String getServiceUrl() {
      return this.serviceUrl;
   }

   public boolean getNeedGatewayAuth() {
      return this.needGatewayAuth;
   }

   public String getSecret() {
      return this.secret;
   }

   public void setServiceUrl(String serviceUrl) {
      this.serviceUrl = serviceUrl;
   }
}
