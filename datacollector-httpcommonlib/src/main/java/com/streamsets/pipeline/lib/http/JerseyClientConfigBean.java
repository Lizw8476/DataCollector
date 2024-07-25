package com.streamsets.pipeline.lib.http;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.el.TimeUnitEL;
import com.streamsets.pipeline.lib.http.logging.RequestLoggingConfigBean;
import com.streamsets.pipeline.lib.http.oauth2.OAuth2ConfigBean;
import com.streamsets.pipeline.lib.tls.TlsConfigBean;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import org.apache.commons.lang.StringUtils;
import org.glassfish.jersey.client.RequestEntityProcessing;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JerseyClientConfigBean {
   private static final Logger LOG = LoggerFactory.getLogger(JerseyClientConfigBean.class);
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Request Transfer Encoding",
      defaultValue = "BUFFERED",
      displayPosition = 100,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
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
      group = "#0"
   )
   @ValueChooserModel(HttpCompressionChooserValues.class)
   public HttpCompressionType httpCompression;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Connect Timeout",
      elDefs = {TimeUnitEL.class},
      min = 1L,
      defaultValue = "${unit:toMilliseconds(250, second)}",
      description = "HTTP connection timeout in milliseconds. Must be greater than 0.",
      displayPosition = 120,
      displayMode = DisplayMode.ADVANCED,
      group = "HTTP"
   )
   public int connectTimeoutMillis;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Read Timeout",
      elDefs = {TimeUnitEL.class},
      min = 1L,
      defaultValue = "${unit:toMilliseconds(30, second)}",
      description = "HTTP read timeout in milliseconds. Must be greater than 0.",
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
      displayMode = DisplayMode.BASIC,
      group = "HTTP"
   )
   @ValueChooserModel(AuthenticationTypeChooserValues.class)
   public AuthenticationType authType;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Principal",
      defaultValue = "",
      description = "Principal to be used to authenticate using Kerberos/SPNEGO",
      displayPosition = 151,
      displayMode = DisplayMode.ADVANCED,
      group = "HTTP",
      dependsOn = "authType",
      triggeredByValue = {"KERBEROS_SPNEGO"}
   )
   public String spnegoPrincipal;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Principal Password",
      displayMode = DisplayMode.ADVANCED,
      defaultValue = "",
      description = "Principal to be used to authenticate using Kerberos/SPNEGO",
      displayPosition = 151,
      group = "HTTP",
      dependsOn = "authType",
      triggeredByValue = {"KERBEROS_SPNEGO"}
   )
   public CredentialValue spnegoPrincipalPassword;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Keytab File",
      displayMode = DisplayMode.ADVANCED,
      defaultValue = "",
      description = "Keytab file path where to find the principal.",
      displayPosition = 152,
      group = "HTTP",
      dependsOn = "authType",
      triggeredByValue = {"KERBEROS_SPNEGO"}
   )
   public String spnegoKeytabFile;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Use OAuth 2",
      description = "Use OAuth 2 to get access tokens",
      defaultValue = "false",
      displayPosition = 155,
      displayMode = DisplayMode.BASIC,
      group = "HTTP",
      dependsOn = "authType",
      triggeredByValue = {"NONE", "BASIC", "DIGEST", "UNIVERSAL"}
   )
   public boolean useOAuth2;
   @ConfigDefBean(
      groups = {"CREDENTIALS"}
   )
   public OAuthConfigBean oauth;
   @ConfigDefBean(
      groups = {"OAUTH2"}
   )
   public OAuth2ConfigBean oauth2;
   @ConfigDefBean(
      groups = {"CREDENTIALS"}
   )
   public PasswordAuthConfigBean basicAuth;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Use Proxy",
      defaultValue = "false",
      displayPosition = 160,
      group = "HTTP",
      displayMode = DisplayMode.ADVANCED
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

   public JerseyClientConfigBean() {
      this.transferEncoding = RequestEntityProcessing.BUFFERED;
      this.httpCompression = HttpCompressionType.NONE;
      this.connectTimeoutMillis = 250000;
      this.readTimeoutMillis = 30000;
      this.authType = AuthenticationType.NONE;
      this.spnegoPrincipal = "";
      this.spnegoPrincipalPassword = () -> {
         return "";
      };
      this.spnegoKeytabFile = "";
      this.useOAuth2 = false;
      this.oauth = new OAuthConfigBean();
      this.oauth2 = new OAuth2ConfigBean();
      this.basicAuth = new PasswordAuthConfigBean();
      this.useProxy = false;
      this.proxy = new HttpProxyConfigBean();
      this.tlsConfig = new TlsConfigBean();
      this.requestLoggingConfig = new RequestLoggingConfigBean();
   }

   public void init(Stage.Context context, String groupName, String prefix, List issues) {
      if (this.useProxy && !StringUtils.isEmpty(this.proxy.uri)) {
         try {
            (new URI(this.proxy.uri)).toURL();
         } catch (MalformedURLException | URISyntaxException var6) {
            LOG.error("Invalid URL: " + this.proxy.uri, var6);
            issues.add(context.createConfigIssue(groupName, prefix + "proxy.uri", Errors.HTTP_13, new Object[]{var6.toString()}));
         }
      }

      if (this.authType != AuthenticationType.NONE) {
         this.oauth2.clientId = null;
         this.oauth2.clientSecret = null;
      }

   }
}
