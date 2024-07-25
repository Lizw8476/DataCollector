package com.streamsets.pipeline.stage.origin.websocket;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.http.AuthenticationType;
import com.streamsets.pipeline.lib.http.PasswordAuthConfigBean;
import com.streamsets.pipeline.lib.tls.TlsConfigBean;
import com.streamsets.pipeline.lib.websocket.AuthenticationTypeChooserValues;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;
import com.streamsets.pipeline.stage.origin.websocketserver.DataFormatChooserValues;
import java.util.HashMap;
import java.util.Map;

public class WebSocketClientSourceConfigBean {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Resource URL",
      defaultValue = "ws://localhost:18630/rest/v1/webSocket?type=status",
      description = "The WebSocket resource URL",
      elDefs = {RecordEL.class},
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "WEB_SOCKET"
   )
   public String resourceUrl = "";
   @ConfigDef(
      required = false,
      type = Type.MAP,
      label = "Headers",
      description = "Headers to include in the request",
      displayPosition = 20,
      elDefs = {RecordEL.class},
      displayMode = DisplayMode.BASIC,
      group = "WEB_SOCKET"
   )
   public Map headers = new HashMap();
   @ConfigDef(
      required = false,
      type = Type.TEXT,
      label = "Request Data",
      description = "Data that should be sent as initial message after connecting to the WebSocket Server",
      displayPosition = 25,
      lines = 2,
      displayMode = DisplayMode.BASIC,
      group = "WEB_SOCKET"
   )
   public String requestBody = "";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Authentication Type",
      defaultValue = "NONE",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "WEB_SOCKET"
   )
   @ValueChooserModel(AuthenticationTypeChooserValues.class)
   public AuthenticationType authType;
   @ConfigDefBean(
      groups = {"CREDENTIALS"}
   )
   public PasswordAuthConfigBean basicAuth;
   @ConfigDefBean(
      groups = {"TLS"}
   )
   public TlsConfigBean tlsConfig;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Data Format",
      description = "WebSocket payload data format",
      displayPosition = 1,
      displayMode = DisplayMode.BASIC,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(DataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataParserFormatConfig dataFormatConfig;
   @ConfigDefBean(
      groups = {"ADVANCED"}
   )
   public ProxyConfig proxyConfig;

   public WebSocketClientSourceConfigBean() {
      this.authType = AuthenticationType.NONE;
      this.basicAuth = new PasswordAuthConfigBean();
      this.tlsConfig = new TlsConfigBean();
      this.dataFormatConfig = new DataParserFormatConfig();
   }
}
