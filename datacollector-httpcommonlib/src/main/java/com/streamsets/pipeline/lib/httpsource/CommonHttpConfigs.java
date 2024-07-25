package com.streamsets.pipeline.lib.httpsource;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.http.HttpConfigs;
import com.streamsets.pipeline.lib.tls.TlsConfigBean;

public abstract class CommonHttpConfigs extends HttpConfigs {
   @ConfigDefBean(
      groups = {"TLS"}
   )
   public TlsConfigBean tlsConfigBean = new TlsConfigBean();
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Require Client Authentication",
      description = "Enable if SSL needs client authentication (MASSL/MTLS/Two-Way-SSL/Mutual SSL authentication Support). Any client that has its certificate in the server's truststore will be able to establish a TLS connection to the server",
      defaultValue = "false",
      displayPosition = 1010,
      group = "TLS",
      dependsOn = "tlsConfigBean.tlsEnabled",
      triggeredByValue = {"true"}
   )
   public boolean needClientAuth = false;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Use API Gateway",
      description = "Enable to use Data Collector instance as API gateway",
      defaultValue = "false",
      displayPosition = 5,
      displayMode = DisplayMode.BASIC,
      group = "HTTP"
   )
   public boolean useApiGateway = false;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Gateway Service Name",
      description = "Name of the Gateway Service used in the REST Service URL - <Data Collector Instance URL>/rest/v1/gateway/<service name>",
      displayPosition = 7,
      displayMode = DisplayMode.BASIC,
      group = "HTTP",
      dependsOn = "useApiGateway",
      triggeredByValue = {"true"}
   )
   public String serviceName;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Require Gateway Authentication",
      description = "Enable to use protected Data Collector instance URL <Data Collector Instance URL>/rest/v1/gateway/<service name>. If not enabled, REST service uses unprotected Data Collector instance URL <Data Collector Instance URL>/public-rest/v1/gateway/<service name>",
      defaultValue = "false",
      displayPosition = 8,
      displayMode = DisplayMode.BASIC,
      group = "HTTP",
      dependsOn = "useApiGateway",
      triggeredByValue = {"true"}
   )
   public boolean needGatewayAuth = false;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "8000",
      label = "HTTP Listening Port",
      description = "HTTP endpoint to listen for data",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "HTTP",
      min = 1L,
      max = 65535L
   )
   public int port;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "10",
      label = "Max Concurrent Requests",
      description = "Maximum number of concurrent requests allowed by the origin",
      displayPosition = 15,
      displayMode = DisplayMode.ADVANCED,
      group = "HTTP",
      min = 1L,
      max = 200L
   )
   public int maxConcurrentRequests;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Application ID in URL",
      description = "Select if the application ID is in a URL query parameter rather than in the request header - http://localhost:8000?sdcApplicationId=<Application ID>",
      displayPosition = 21,
      displayMode = DisplayMode.ADVANCED,
      group = "HTTP"
   )
   public boolean appIdViaQueryParamAllowed;
   private int maxHttpRequestSizeKB = -1;
   private String gatewaySecret = "";

   public CommonHttpConfigs() {
      super("HTTP", "httpConfigs.");
   }

   public int getPort() {
      return this.useApiGateway ? 0 : this.port;
   }

   public int getMaxConcurrentRequests() {
      return this.maxConcurrentRequests;
   }

   public void setMaxHttpRequestSizeKB(int size) {
      this.maxHttpRequestSizeKB = size;
   }

   public int getMaxHttpRequestSizeKB() {
      return this.maxHttpRequestSizeKB;
   }

   public boolean isTlsEnabled() {
      return this.tlsConfigBean.isEnabled();
   }

   public boolean isAppIdViaQueryParamAllowed() {
      return this.appIdViaQueryParamAllowed;
   }

   public TlsConfigBean getTlsConfigBean() {
      return this.tlsConfigBean;
   }

   public boolean getNeedClientAuth() {
      return this.needClientAuth;
   }

   public boolean useApiGateway() {
      return this.useApiGateway;
   }

   public String getGatewayServiceName() {
      return this.serviceName;
   }

   public boolean getNeedGatewayAuth() {
      return this.needGatewayAuth;
   }

   public void setGatewaySecret(String secret) {
      this.gatewaySecret = secret;
   }

   public String getGatewaySecret() {
      return this.gatewaySecret;
   }
}
