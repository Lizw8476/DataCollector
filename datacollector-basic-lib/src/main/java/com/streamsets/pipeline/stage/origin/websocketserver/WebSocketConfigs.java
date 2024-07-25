package com.streamsets.pipeline.stage.origin.websocketserver;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.http.HttpConfigs;
import com.streamsets.pipeline.lib.tls.TlsConfigBean;
import com.streamsets.pipeline.lib.websocket.Groups;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class WebSocketConfigs extends HttpConfigs {
   @ConfigDefBean(
      groups = {"TLS"}
   )
   public TlsConfigBean tlsConfigBean = new TlsConfigBean();
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "8080",
      label = "WebSocket Listening Port",
      description = "WebSocket endpoint to listen for data.",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "WEB_SOCKET",
      min = 1L,
      max = 65535L
   )
   public int port;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "10",
      label = "Max Concurrent Requests",
      description = "Maximum number of concurrent requests allowed by the origin.",
      displayPosition = 15,
      displayMode = DisplayMode.ADVANCED,
      group = "WEB_SOCKET",
      min = 1L,
      max = 200L
   )
   public int maxConcurrentRequests;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Application ID",
      description = "Only WebSocket requests presenting this token will be accepted.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "WEB_SOCKET"
   )
   public CredentialValue appId = () -> {
      return "";
   };
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Application ID in URL",
      description = "Use when the application ID is included in a query parameter in the URL instead of in the request header - ws://localhost:8000?sdcApplicationId=<Application ID>",
      displayPosition = 21,
      displayMode = DisplayMode.BASIC,
      group = "WEB_SOCKET"
   )
   public boolean appIdViaQueryParamAllowed;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Max Request Size (MB)",
      defaultValue = "100",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      group = "WEB_SOCKET",
      min = 1L,
      max = 2147483647L
   )
   public int maxRequestSizeMB;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Idle Timeout (ms)",
      defaultValue = "20000",
      displayPosition = 35,
      displayMode = DisplayMode.ADVANCED,
      group = "WEB_SOCKET",
      min = 1L,
      max = 2147483647L
   )
   public int idleTimeout;

   public WebSocketConfigs() {
      super(Groups.WEB_SOCKET.name(), "webSocketConfigs.");
   }

   public int getPort() {
      return this.port;
   }

   public int getMaxConcurrentRequests() {
      return this.maxConcurrentRequests;
   }

   public List getAppIds() {
      return new ArrayList(Arrays.asList(this.appId));
   }

   public int getMaxHttpRequestSizeKB() {
      return this.maxRequestSizeMB;
   }

   public boolean isTlsEnabled() {
      return this.tlsConfigBean.tlsEnabled;
   }

   public boolean isAppIdViaQueryParamAllowed() {
      return this.appIdViaQueryParamAllowed;
   }

   public TlsConfigBean getTlsConfigBean() {
      return this.tlsConfigBean;
   }

   public boolean isApplicationIdEnabled() {
      return true;
   }

   int getMaxRequestSizeMB() {
      return this.maxRequestSizeMB;
   }

   int getIdleTimeout() {
      return this.idleTimeout;
   }
}
