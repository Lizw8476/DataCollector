package com.streamsets.pipeline.api.gateway;

public interface GatewayInfo {
   String getPipelineId();

   String getServiceName();

   String getServiceUrl();

   boolean getNeedGatewayAuth();

   String getSecret();
}
