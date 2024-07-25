package com.streamsets.pipeline.lib.http;

import com.google.common.base.Strings;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.util.ExceptionUtils;
import com.streamsets.pipeline.stage.util.http.SecurePropertyConfig;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.net.Authenticator;
import java.net.PasswordAuthentication;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import javax.ws.rs.NotFoundException;
import javax.ws.rs.client.Client;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.core.Feature;
import javax.ws.rs.core.MultivaluedHashMap;
import javax.ws.rs.core.MultivaluedMap;
import org.glassfish.jersey.client.ClientConfig;
import org.glassfish.jersey.client.filter.EncodingFilter;
import org.glassfish.jersey.client.oauth1.AccessToken;
import org.glassfish.jersey.grizzly.connector.GrizzlyConnectorProvider;
import org.glassfish.jersey.logging.LoggingFeature;
import org.glassfish.jersey.message.GZipEncoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HttpClientCommon {
   private static final Logger LOG = LoggerFactory.getLogger(HttpClientCommon.class);
   public static final String REQUEST_LOGGER_NM = "com.streamsets.http.RequestLogger";
   private static final java.util.logging.Logger REQUEST_LOGGER = java.util.logging.Logger.getLogger("com.streamsets.http.RequestLogger");
   private static final String RESOURCE_CONFIG_NAME = "resourceUrl";
   private static final String HTTP_METHOD_CONFIG_NAME = "httpMethod";
   private static final String HEADER_CONFIG_NAME = "headers";
   public static final String DATA_FORMAT_CONFIG_PREFIX = "conf.dataFormatConfig.";
   private static final String SSL_CONFIG_PREFIX = "conf.tlsConfig.";
   private static final String VAULT_EL_PREFIX = "vault:read";
   private static final String OAUTH2_GROUP = "OAUTH2";
   private static final String CONF_CLIENT_OAUTH2_TOKEN_URL = "conf.client.oauth2.tokenUrl";
   public static final String SPNEGO_CLIENT_LOGIN = "client {\n  com.sun.security.auth.module.Krb5LoginModule required\n  principal = \"%s\"\n  debug=false\n  useKeyTab=true\n  keyTab=\"%s\"\n  refreshKrb5Config=true\n  storeKey=true;\n};";
   public static final String JAVAX_SECURITY_AUTH_USE_SUBJECT_CREDS_ONLY = "javax.security.auth.useSubjectCredsOnly";
   public static final String JAVA_SECURITY_AUTH_LOGIN_CONFIG = "java.security.auth.login.config";
   private final JerseyClientConfigBean jerseyClientConfig;
   private Stage.Context context;
   private AccessToken authToken;
   private Client client = null;
   private ELVars resourceVars;
   private ELVars methodVars;
   private ELVars headerVars;
   private ELEval resourceEval;
   private ELEval methodEval;
   private ELEval headerEval;
   private ClientBuilder clientBuilder;
   private boolean clientInitialized;

   public HttpClientCommon(JerseyClientConfigBean jerseyClientConfig) {
      this.jerseyClientConfig = jerseyClientConfig;
   }

   public List init(List issues, Stage.Context context) {
      this.context = context;
      if (this.jerseyClientConfig.tlsConfig.isEnabled()) {
         this.jerseyClientConfig.tlsConfig.init(context, Groups.TLS.name(), "conf.tlsConfig.", issues);
      }

      this.resourceVars = context.createELVars();
      this.resourceEval = context.createELEval("resourceUrl");
      this.methodVars = context.createELVars();
      this.methodEval = context.createELEval("httpMethod");
      this.headerVars = context.createELVars();
      this.headerEval = context.createELEval("headers");
      String proxyUsername = null;
      String proxyPassword = null;
      if (this.jerseyClientConfig.useProxy) {
         proxyUsername = this.jerseyClientConfig.proxy.resolveUsername(context, Groups.PROXY.name(), "conf.client.proxy.", issues);
         proxyPassword = this.jerseyClientConfig.proxy.resolvePassword(context, Groups.PROXY.name(), "conf.client.proxy.", issues);
      }

      this.jerseyClientConfig.init(context, Groups.PROXY.name(), "conf.client.", issues);
      if (issues.isEmpty()) {
         ClientConfig clientConfig = (new ClientConfig()).property("jersey.config.client.connectTimeout", this.jerseyClientConfig.connectTimeoutMillis).property("jersey.config.client.readTimeout", this.jerseyClientConfig.readTimeoutMillis).property("jersey.config.client.async.threadPoolSize", 10).property("jersey.config.client.request.entity.processing", this.jerseyClientConfig.transferEncoding).property("jersey.config.client.useEncoding", this.jerseyClientConfig.httpCompression.getValue());
         if (this.jerseyClientConfig.useProxy) {
            clientConfig = clientConfig.connectorProvider(new GrizzlyConnectorProvider(new GrizzlyClientCustomizer(this.jerseyClientConfig.useProxy, proxyUsername, proxyPassword)));
         }

         this.clientBuilder = ClientBuilder.newBuilder().withConfig(clientConfig);
         if (this.jerseyClientConfig.requestLoggingConfig.enableRequestLogging) {
            Feature feature = new LoggingFeature(REQUEST_LOGGER, Level.parse(this.jerseyClientConfig.requestLoggingConfig.logLevel), this.jerseyClientConfig.requestLoggingConfig.verbosity, this.jerseyClientConfig.requestLoggingConfig.maxEntitySize);
            this.clientBuilder = (ClientBuilder)this.clientBuilder.register(feature);
         }

         this.configureCompression(this.clientBuilder);
         if (this.jerseyClientConfig.useProxy) {
            JerseyClientUtil.configureProxy(this.jerseyClientConfig.proxy.uri, proxyUsername, proxyPassword, this.clientBuilder);
         }

         JerseyClientUtil.configureSslContext(this.jerseyClientConfig.tlsConfig, this.clientBuilder);
         this.clientBuilder.property("jersey.config.client.suppressHttpComplianceValidation", true);
         this.configureAuthAndBuildClient(this.clientBuilder, issues);
         if (this.jerseyClientConfig.authType.equals(AuthenticationType.KERBEROS_SPNEGO)) {
            final String principal = this.jerseyClientConfig.spnegoPrincipal;
            String keytab = this.jerseyClientConfig.spnegoKeytabFile;
            final CredentialValue princPass = this.jerseyClientConfig.spnegoPrincipalPassword;
            String pathnameSpnegoConf = context.getResourcesDirectory() + "/spnego.conf";
            File f = new File(pathnameSpnegoConf);

            try {
               PrintWriter pw = new PrintWriter(f);
               pw.println(String.format("client {\n  com.sun.security.auth.module.Krb5LoginModule required\n  principal = \"%s\"\n  debug=false\n  useKeyTab=true\n  keyTab=\"%s\"\n  refreshKrb5Config=true\n  storeKey=true;\n};", principal, keytab));
               pw.close();
            } catch (IOException var12) {
               throw new StageException(Errors.HTTP_36, new Object[]{var12});
            }

            System.setProperty("javax.security.auth.useSubjectCredsOnly", "false");
            System.setProperty("java.security.auth.login.config", pathnameSpnegoConf);
            Authenticator.setDefault(new Authenticator() {
               protected PasswordAuthentication getPasswordAuthentication() {
                  String kuser = principal;
                  String kpass = princPass.get();
                  return new PasswordAuthentication(kuser, kpass.toCharArray());
               }
            });
         }
      }

      return issues;
   }

   private void configureCompression(ClientBuilder clientBuilder) {
      if (this.jerseyClientConfig.httpCompression != null) {
         switch (this.jerseyClientConfig.httpCompression) {
            case SNAPPY:
               clientBuilder.register(SnappyEncoder.class);
               break;
            case GZIP:
               clientBuilder.register(GZipEncoder.class);
            case NONE:
         }

         clientBuilder.register(EncodingFilter.class);
      }

   }

   private void configureAuthAndBuildClient(ClientBuilder clientBuilder, List issues) {
      String username;
      String password;
      if (this.jerseyClientConfig.authType == AuthenticationType.OAUTH) {
         username = this.jerseyClientConfig.oauth.resolveConsumerKey(this.context, "CREDENTIALS", "conf.oauth.", issues);
         password = this.jerseyClientConfig.oauth.resolveConsumerSecret(this.context, "CREDENTIALS", "conf.oauth.", issues);
         String token = this.jerseyClientConfig.oauth.resolveToken(this.context, "CREDENTIALS", "conf.oauth.", issues);
         String tokenSecret = this.jerseyClientConfig.oauth.resolveTokenSecret(this.context, "CREDENTIALS", "conf.oauth.", issues);
         if (issues.isEmpty()) {
            this.authToken = JerseyClientUtil.configureOAuth1(username, password, token, tokenSecret, clientBuilder);
         }
      } else if (this.jerseyClientConfig.authType.isOneOf(new AuthenticationType[]{AuthenticationType.DIGEST, AuthenticationType.BASIC, AuthenticationType.UNIVERSAL})) {
         username = this.jerseyClientConfig.basicAuth.resolveUsername(this.context, "CREDENTIALS", "conf.basicAuth.", issues);
         password = this.jerseyClientConfig.basicAuth.resolvePassword(this.context, "CREDENTIALS", "conf.basicAuth.", issues);
         if (issues.isEmpty()) {
            JerseyClientUtil.configurePasswordAuth(this.jerseyClientConfig.authType, username, password, clientBuilder);
         }
      }

      try {
         this.buildNewAuthenticatedClient(issues, false);
         this.clientInitialized = true;
      } catch (StageException var7) {
         ExceptionUtils.throwUndeclared(var7);
      }

   }

   private void buildNewAuthenticatedClient(List issues, boolean throwExceptions) throws StageException {
      if (!throwExceptions && issues == null) {
         throw new IllegalArgumentException("issues list must be non-null if not throwing exceptions");
      } else {
         this.client = this.clientBuilder.build();
         this.client.property("jersey.config.client.httpUrlConnection.setMethodWorkaround", true);
         if (this.jerseyClientConfig.useOAuth2) {
            try {
               if (this.clientInitialized) {
                  LOG.debug("client was already initialized; doing OAuth2 reInit");
                  this.jerseyClientConfig.oauth2.reInit(this.client);
               } else {
                  LOG.debug("client was not yet initialized; doing OAuth2 init");
                  this.jerseyClientConfig.oauth2.init(this.context, issues, this.client);
               }
            } catch (AuthenticationFailureException var4) {
               LOG.error("OAuth2 Authentication failed", var4);
               if (throwExceptions) {
                  throw new StageException(Errors.HTTP_21, new Object[]{var4});
               }

               issues.add(this.context.createConfigIssue("OAUTH2", "conf.client.oauth2.tokenUrl", Errors.HTTP_21, new Object[0]));
            } catch (IOException var5) {
               LOG.error("OAuth2 Authentication Response does not contain access token", var5);
               if (throwExceptions) {
                  throw new StageException(Errors.HTTP_22, new Object[]{var5});
               }

               issues.add(this.context.createConfigIssue("OAUTH2", "conf.client.oauth2.tokenUrl", Errors.HTTP_22, new Object[0]));
            } catch (StageException var6) {
               LOG.error(Errors.HTTP_30.getMessage(), var6.toString(), var6);
               if (throwExceptions) {
                  throw var6;
               }

               issues.add(this.context.createConfigIssue("OAUTH2", "conf.client.oauth2.tokenUrl", Errors.HTTP_30, new Object[]{var6.toString()}));
            } catch (NotFoundException var7) {
               LOG.error(Utils.format(Errors.HTTP_24.getMessage(), new Object[]{this.jerseyClientConfig.oauth2.tokenUrl, this.jerseyClientConfig.oauth2.transferEncoding}), var7);
               if (throwExceptions) {
                  throw new StageException(Errors.HTTP_24, new Object[]{this.jerseyClientConfig.oauth2.tokenUrl, this.jerseyClientConfig.oauth2.transferEncoding, var7});
               }

               issues.add(this.context.createConfigIssue("OAUTH2", "conf.client.oauth2.tokenUrl", Errors.HTTP_24, new Object[]{this.jerseyClientConfig.oauth2.tokenUrl, this.jerseyClientConfig.oauth2.transferEncoding}));
            }
         }

      }
   }

   public Client buildNewClient() throws StageException {
      this.buildNewAuthenticatedClient(null, true);
      return this.getClient();
   }

   public boolean requestContainsSensitiveInfo(Map headers, String requestBody) {
      boolean sensitive = false;
      Iterator var4 = headers.entrySet().iterator();

      while(var4.hasNext()) {
         Map.Entry header = (Map.Entry)var4.next();
         if (((String)header.getKey()).contains("vault:read") || ((String)header.getValue()).contains("vault:read")) {
            sensitive = true;
            break;
         }
      }

      if (requestBody != null && requestBody.contains("vault:read")) {
         sensitive = true;
      }

      return sensitive;
   }

   public MultivaluedMap resolveHeaders(Map headers, List secureHeaders, Record record) {
      RecordEL.setRecordInContext(this.headerVars, record);
      MultivaluedMap requestHeaders = new MultivaluedHashMap();
      Iterator var5 = headers.entrySet().iterator();

      while(var5.hasNext()) {
         Map.Entry entry = (Map.Entry)var5.next();
         List header = new ArrayList(1);
         Object resolvedValue = this.headerEval.eval(this.headerVars, (String)entry.getValue(), String.class);
         header.add(resolvedValue);
         requestHeaders.put((String)entry.getKey(), header);
      }

      var5 = secureHeaders.iterator();

      while(var5.hasNext()) {
         SecurePropertyConfig securePropertyConfig = (SecurePropertyConfig)var5.next();
         if (!Strings.isNullOrEmpty(securePropertyConfig.key)) {
            requestHeaders.put(securePropertyConfig.key, Collections.singletonList(securePropertyConfig.value.get()));
         }
      }

      return requestHeaders;
   }

   public HttpMethod getHttpMethod(HttpMethod httpMethod, String methodExpression, Record record) throws ELEvalException {
      if (httpMethod != HttpMethod.EXPRESSION) {
         return httpMethod;
      } else {
         RecordEL.setRecordInContext(this.methodVars, record);
         return HttpMethod.valueOf((String)this.methodEval.eval(this.methodVars, methodExpression, String.class));
      }
   }

   public Client getClient() {
      return this.client;
   }

   public AccessToken getAuthToken() {
      return this.authToken;
   }

   public String getResolvedUrl(String resourceUrl, Record record) throws ELEvalException {
      RecordEL.setRecordInContext(this.resourceVars, record);
      TimeEL.setCalendarInContext(this.resourceVars, Calendar.getInstance());
      TimeNowEL.setTimeNowInContext(this.resourceVars, new Date());
      return (String)this.resourceEval.eval(this.resourceVars, resourceUrl, String.class);
   }

   public void destroy() {
      if (this.client != null) {
         this.client.close();
      }

   }

   static {
      REQUEST_LOGGER.setLevel(Level.ALL);
   }
}
