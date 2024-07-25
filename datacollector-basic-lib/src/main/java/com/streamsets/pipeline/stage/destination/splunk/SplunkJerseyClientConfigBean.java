package com.streamsets.pipeline.stage.destination.splunk;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.http.AuthenticationType;
import com.streamsets.pipeline.lib.http.AuthenticationTypeChooserValues;
import com.streamsets.pipeline.lib.http.HttpCompressionChooserValues;
import com.streamsets.pipeline.lib.http.HttpCompressionType;
import com.streamsets.pipeline.lib.http.HttpProxyConfigBean;
import com.streamsets.pipeline.lib.http.RequestEntityProcessingChooserValues;
import com.streamsets.pipeline.lib.http.logging.RequestLoggingConfigBean;
import com.streamsets.pipeline.lib.tls.TlsConfigBean;
import java.util.HashMap;
import java.util.Map;
import org.glassfish.jersey.client.RequestEntityProcessing;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SplunkJerseyClientConfigBean {
   private static final Logger LOG = LoggerFactory.getLogger(SplunkJerseyClientConfigBean.class);
   @ConfigDef(
      required = false,
      type = Type.MAP,
      label = "Additional HTTP Headers",
      description = "Additional headers to set for the request",
      evaluation = Evaluation.EXPLICIT,
      displayPosition = 90,
      displayMode = DisplayMode.ADVANCED,
      elDefs = {RecordEL.class},
      group = "HTTP"
   )
   public Map headers = new HashMap();
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Request Transfer Encoding",
      defaultValue = "BUFFERED",
      displayPosition = 100,
      displayMode = DisplayMode.ADVANCED,
      group = "HTTP"
   )
   @ValueChooserModel(RequestEntityProcessingChooserValues.class)
   public RequestEntityProcessing transferEncoding;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "HTTP Compression",
      defaultValue = "NONE",
      displayPosition = 110,
      displayMode = DisplayMode.ADVANCED,
      group = "HTTP"
   )
   @ValueChooserModel(HttpCompressionChooserValues.class)
   public HttpCompressionType httpCompression;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Connect Timeout",
      defaultValue = "0",
      description = "HTTP connection timeout in milliseconds. 0 means no timeout.",
      displayPosition = 120,
      displayMode = DisplayMode.ADVANCED,
      group = "HTTP"
   )
   public int connectTimeoutMillis;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Read Timeout",
      defaultValue = "0",
      description = "HTTP read timeout in milliseconds. 0 means no timeout.",
      displayPosition = 130,
      displayMode = DisplayMode.ADVANCED,
      group = "HTTP"
   )
   public int readTimeoutMillis;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Authentication Type",
      defaultValue = "NONE",
      displayPosition = 150,
      displayMode = DisplayMode.ADVANCED,
      group = "HTTP"
   )
   @ValueChooserModel(AuthenticationTypeChooserValues.class)
   public AuthenticationType authType;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Use Proxy",
      defaultValue = "false",
      displayPosition = 160,
      displayMode = DisplayMode.ADVANCED,
      group = "HTTP"
   )
   public boolean useProxy;
   @ConfigDefBean(
      groups = {"PROXY"}
   )
   public HttpProxyConfigBean proxy;
   @ConfigDefBean(
      groups = {"TLS"}
   )
   public TlsConfigBean tlsConfig;
   @ConfigDefBean(
      groups = {"LOGGING"}
   )
   public RequestLoggingConfigBean requestLoggingConfig;

   public SplunkJerseyClientConfigBean() {
      this.transferEncoding = RequestEntityProcessing.BUFFERED;
      this.httpCompression = HttpCompressionType.NONE;
      this.connectTimeoutMillis = 0;
      this.readTimeoutMillis = 0;
      this.authType = AuthenticationType.NONE;
      this.useProxy = false;
      this.proxy = new HttpProxyConfigBean();
      this.tlsConfig = new TlsConfigBean();
      this.requestLoggingConfig = new RequestLoggingConfigBean();
   }
}
