package com.streamsets.pipeline.lib.salesforce.connection;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.salesforce.connection.mutualauth.MutualAuthConfigBean;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;
import java.util.Date;
import javax.ws.rs.client.Client;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.Entity;
import javax.ws.rs.core.Response;

@LimitedPrivate
@Unstable
@ConnectionDef(
   label = "Salesforce",
   type = "STREAMSETS_SALESFORCE",
   description = "Connects to Salesforce and Salesforce Einstein Analytics",
   version = 3,
   upgraderDef = "upgrader/SalesforceConnection.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR}
)
@ConfigGroups(SalesforceConnectionGroups.class)
public class SalesforceConnection {
   public final String VERSION_REGEX = "\\d+\\.?\\d+\\.?\\d+";
   public static final String TYPE = "STREAMSETS_SALESFORCE";
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      defaultValue = "login.salesforce.com",
      required = true,
      type = Type.STRING,
      label = "Auth Endpoint",
      displayPosition = 10,
      group = "FORCE"
   )
   public String authEndpoint;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      defaultValue = "60.0",
      required = true,
      type = Type.STRING,
      label = "API Version",
      displayPosition = 20,
      group = "FORCE"
   )
   public String apiVersion;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.MODEL,
      defaultValue = "BASIC",
      label = "Authentication Type",
      description = "Method to authenticate to Salesforce API.",
      displayPosition = 30,
      group = "FORCE"
   )
   @ValueChooserModel(AuthTypeChooserValues.class)
   public AuthType authType;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.CREDENTIAL,
      label = "Username",
      displayPosition = 40,
      group = "FORCE"
   )
   public CredentialValue username;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.CREDENTIAL,
      label = "Password",
      displayPosition = 50,
      dependsOn = "authType",
      triggeredByValue = {"BASIC"},
      group = "FORCE"
   )
   public CredentialValue password;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.CREDENTIAL,
      label = "Consumer Key",
      description = "Consumer Key for connected app. Used as the client ID in the OAuth flow.",
      displayPosition = 60,
      dependsOn = "authType",
      triggeredByValue = {"OAUTH"},
      group = "FORCE"
   )
   public CredentialValue consumerKey;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.CREDENTIAL,
      label = "Private Key",
      description = "Private key for signing JWT. Should correspond the certificate uploaded in the Salesforce UI for the connected app. Should be stored in a credential vault and retried via a credential EL call, but can be uploaded directly as a base-64 encoded string.",
      displayPosition = 80,
      dependsOn = "authType",
      triggeredByValue = {"OAUTH"},
      group = "FORCE"
   )
   public CredentialValue privateKey;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      label = "Use Proxy",
      type = Type.BOOLEAN,
      description = "Connect to Salesforce via a proxy server.",
      defaultValue = "false",
      displayPosition = 10,
      group = "ADVANCED"
   )
   public boolean useProxy = false;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      label = "Proxy Hostname",
      type = Type.STRING,
      description = "Proxy Server Hostname",
      defaultValue = "",
      displayPosition = 20,
      group = "ADVANCED",
      dependsOn = "useProxy",
      triggeredByValue = {"true"}
   )
   public String proxyHostname = "";
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      label = "Proxy Port",
      type = Type.NUMBER,
      description = "Proxy Server Hostname",
      defaultValue = "",
      displayPosition = 30,
      group = "ADVANCED",
      dependsOn = "useProxy",
      triggeredByValue = {"true"}
   )
   public int proxyPort = 0;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      label = "Proxy Requires Credentials",
      type = Type.BOOLEAN,
      description = "Enable if you need to supply a username/password to connect via the proxy server.",
      defaultValue = "false",
      displayPosition = 40,
      group = "ADVANCED",
      dependsOn = "useProxy",
      triggeredByValue = {"true"}
   )
   public boolean useProxyCredentials = false;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      label = "Proxy Realm",
      type = Type.CREDENTIAL,
      description = "Authentication realm for the proxy server.",
      displayPosition = 50,
      group = "ADVANCED",
      dependencies = {@Dependency(
   configName = "useProxy",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "useProxyCredentials",
   triggeredByValues = {"true"}
)}
   )
   public CredentialValue proxyRealm;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      label = "Proxy Username",
      type = Type.CREDENTIAL,
      description = "Username for the proxy server.",
      displayPosition = 60,
      group = "ADVANCED",
      dependencies = {@Dependency(
   configName = "useProxy",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "useProxyCredentials",
   triggeredByValues = {"true"}
)}
   )
   public CredentialValue proxyUsername;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      label = "Proxy Password",
      type = Type.CREDENTIAL,
      description = "Password for the proxy server.",
      displayPosition = 70,
      group = "ADVANCED",
      dependencies = {@Dependency(
   configName = "useProxy",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "useProxyCredentials",
   triggeredByValues = {"true"}
)}
   )
   public CredentialValue proxyPassword;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Subscribe Timeout",
      description = "Maximum time in seconds to allow for subscribing to a Salesforce channel",
      defaultValue = "10",
      displayPosition = 10000,
      displayMode = DisplayMode.ADVANCED,
      group = "FORCE"
   )
   public int subscribeTimeout;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Connection Handshake Timeout",
      description = "Maximum time in seconds to wait for a Salesforce connection handshake",
      defaultValue = "10",
      displayPosition = 10005,
      displayMode = DisplayMode.ADVANCED,
      group = "FORCE"
   )
   public int handshakeTimeout;
   @ConfigDefBean(
      groups = {"ADVANCED"}
   )
   public MutualAuthConfigBean mutualAuth = new MutualAuthConfigBean();

   public String getBearerToken() throws Exception {
      long nowMillis = System.currentTimeMillis();
      Date now = new Date(nowMillis);
      long expMillis = nowMillis + 180000L;
      Date exp = new Date(expMillis);
      JwtBuilder builder = Jwts.builder().setIssuedAt(now).setIssuer(this.consumerKey.get()).setSubject(this.username.get()).setAudience("https://" + this.authEndpoint).setExpiration(exp);
      SignatureAlgorithm signatureAlgorithm = SignatureAlgorithm.RS256;
      String key = this.privateKey.get().replace("-----BEGIN PRIVATE KEY-----", "").replace("-----END PRIVATE KEY-----", "").replace("-----BEGIN RSA PRIVATE KEY-----", "").replace("-----END RSA PRIVATE KEY-----", "").replace(" ", "").replace("\n", "").replace("\r", "");
      byte[] encoded = Base64.getDecoder().decode(key.getBytes());
      PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(encoded);
      KeyFactory kf = KeyFactory.getInstance("RSA");
      PrivateKey signingKey = kf.generatePrivate(keySpec);
      builder.signWith(signatureAlgorithm, signingKey);
      return builder.compact();
   }

   public SalesforceJWTResponse getSessionConfig() throws Exception {
      String grantType = "urn:ietf:params:oauth:grant-type:jwt-bearer";
      Client client = ClientBuilder.newClient();

      String params;
      try {
         params = "?grant_type=urn:ietf:params:oauth:grant-type:jwt-bearer&assertion=" + this.getBearerToken();
      } catch (Exception var7) {
         throw new JWTGenerationException();
      }

      try {
         Response response = client.target("https://" + this.authEndpoint + "/services/oauth2/token" + params).request().post(Entity.entity(SalesforceJWTResponse.class, "application/json"));
         if (response.getStatus() != 200) {
            throw new SessionIdFailureException();
         } else {
            SalesforceJWTResponse sf = (SalesforceJWTResponse)response.readEntity(SalesforceJWTResponse.class);
            return sf;
         }
      } catch (Exception var6) {
         throw new SessionIdFailureException();
      }
   }
}
