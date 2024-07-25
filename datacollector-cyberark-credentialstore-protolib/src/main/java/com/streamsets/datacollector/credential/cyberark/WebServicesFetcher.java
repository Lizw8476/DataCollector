package com.streamsets.datacollector.credential.cyberark;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Splitter;
import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.SSLContext;
import org.apache.http.Header;
import org.apache.http.HttpHost;
import org.apache.http.auth.AuthScope;
import org.apache.http.auth.UsernamePasswordCredentials;
import org.apache.http.client.AuthCache;
import org.apache.http.client.CredentialsProvider;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.protocol.HttpClientContext;
import org.apache.http.client.utils.URIBuilder;
import org.apache.http.config.Registry;
import org.apache.http.config.RegistryBuilder;
import org.apache.http.config.SocketConfig;
import org.apache.http.conn.socket.PlainConnectionSocketFactory;
import org.apache.http.conn.ssl.NoopHostnameVerifier;
import org.apache.http.conn.ssl.SSLConnectionSocketFactory;
import org.apache.http.impl.auth.BasicScheme;
import org.apache.http.impl.auth.DigestScheme;
import org.apache.http.impl.client.BasicAuthCache;
import org.apache.http.impl.client.BasicCredentialsProvider;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClientBuilder;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.impl.conn.PoolingHttpClientConnectionManager;
import org.apache.http.ssl.SSLContextBuilder;
import org.apache.http.ssl.SSLContexts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WebServicesFetcher implements Fetcher {
   private static final Logger LOG = LoggerFactory.getLogger(WebServicesFetcher.class);
   public static final String APP_ID_PARAM = "AppID";
   public static final String SAFE_PARAM = "Safe";
   public static final String FOLDER_PARAM = "Folder";
   public static final String OBJECT_PARAM = "Object";
   public static final String CONNECTION_TIMEOUT_PARAM = "ConnectionTimeout";
   public static final String FAIL_REQUEST_ON_PASSWORD_CHANGE_PARAM = "FailRequestOnPasswordChange";
   public static final String URL_KEY = "ws.url";
   public static final String APP_ID_KEY = "ws.appId";
   public static final String KEYSTORE_FILE_KEY = "ws.keystoreFile";
   public static final String KEYSTORE_PASSWORD_KEY = "ws.keystorePassword";
   public static final String KEY_PASSWORD_KEY = "ws.keyPassword";
   public static final String TRUSTSTORE_FILE_KEY = "ws.truststoreFile";
   public static final String TRUSTSTORE_PASSWORD_KEY = "ws.truststorePassword";
   public static final String SUPPORTED_PROTOCOLS_KEY = "ws.supportedProtocols";
   public static final String HOSTNAME_VERIFIER_SKIP_KEY = "ws.hostnameVerifier.skip";
   public static final String MAX_CONCURRENT_CONNECTIONS_KEY = "ws.maxConcurrentConnections";
   public static final String VALIDATE_AFTER_INACTIVITY_KEY = "ws.validateAfterInactivity.millis";
   public static final String CONNECTION_TIMEOUT_KEY = "ws.connectionTimeout.millis";
   public static final String PROXY_URI_KEY = "ws.proxyURI";
   public static final String NAME_SEPARATOR_KEY = "ws.nameSeparator";
   public static final String HTTP_AUTH_TYPE_KEY = "ws.http.authentication";
   public static final String HTTP_AUTH_USER_KEY = "ws.http.authentication.user";
   public static final String HTTP_AUTH_PASSWORD_KEY = "ws.http.authentication.password";
   public static final String HTTP_AUTH_NONE = "none";
   public static final String HTTP_AUTH_BASIC = "basic";
   public static final String HTTP_AUTH_DIGEST = "digest";
   private static final Set VALID_HTTP_AUTHENTICATIONS = ImmutableSet.of("none", "basic", "digest");
   public static final String SEPARATOR_CS_PARAM = "separator";
   public static final String CONNECTION_CS_TIMEOUT_PARAM = "ConnectionTimeout";
   private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
   public static final int CONNECTION_TIMEOUT_DEFAULT = 10000;
   public static final int MAX_CONCURRENT_CONNECTIONS_DEFAULT = 10;
   public static final String NAME_SEPARATOR_DEFAULT = "&";
   public static final int VALIDATE_AFTER_INACTIVITY_DEFAULT = 60000;
   private Configuration config;
   private SSLConnectionSocketFactory sslConnectionSocketFactory;
   private PoolingHttpClientConnectionManager connectionManager;
   private HttpClientBuilder httpClientBuilder;
   private String cyberArkUrl;
   private String appId;
   private int connectTimeout;
   private RequestConfig requestConfig;
   private String httpAuth;
   private String httpAuthUser;
   private String httpAuthPassword;
   private CredentialsProvider credentialsProvider;
   private AuthCache authCache;
   private CloseableHttpClient httpClient;
   private String separator;

   protected File getFile(String path) {
      File file = null;
      if (!path.isEmpty()) {
         file = new File(path);
         if (!file.isAbsolute()) {
            String etcDir = this.config.getStreamSetsConfigDir();
            file = new File(etcDir, path);
         }
      }

      return file;
   }

   public void init(Configuration conf) {
      try {
         this.config = conf;
         this.cyberArkUrl = conf.get("ws.url", "").trim();
         if (this.cyberArkUrl.isEmpty()) {
            throw new RuntimeException("CyberArk 'url' configuration not specified");
         } else {
            this.appId = conf.get("ws.appId", "").trim();
            if (this.appId.isEmpty()) {
               throw new RuntimeException("CyberArk 'appId' configuration not specified");
            } else {
               if (this.cyberArkUrl.toLowerCase().startsWith("https:")) {
                  this.sslConnectionSocketFactory = this.createSSLConnectionSocketFactory(conf);
               }

               int maxConnections = conf.get("ws.maxConcurrentConnections", 10);
               int validateAfterInactivityMillis = conf.get("ws.validateAfterInactivity.millis", 60000);
               this.connectTimeout = conf.get("ws.connectionTimeout.millis", 10000);
               this.separator = conf.get("ws.nameSeparator", "&");
               RegistryBuilder registryBuilder = RegistryBuilder.create().register("http", PlainConnectionSocketFactory.INSTANCE);
               if (this.getSslConnectionSocketFactory() != null) {
                  registryBuilder.register("https", this.getSslConnectionSocketFactory());
               }

               Registry socketFactoryRegistry = registryBuilder.build();
               this.connectionManager = new PoolingHttpClientConnectionManager(socketFactoryRegistry);
               SocketConfig socketConfig = SocketConfig.custom().setTcpNoDelay(true).build();
               this.connectionManager.setDefaultSocketConfig(socketConfig);
               this.connectionManager.setMaxTotal(maxConnections);
               this.connectionManager.setDefaultMaxPerRoute(maxConnections);
               this.connectionManager.setValidateAfterInactivity(validateAfterInactivityMillis);
               if (!conf.get("ws.proxyURI", "").trim().isEmpty()) {
                  URI proxyURI = new URI(conf.get("ws.proxyURI", "").trim());
                  HttpHost proxy = new HttpHost(proxyURI.getHost(), proxyURI.getPort());
                  this.requestConfig = RequestConfig.custom().setConnectTimeout(this.getConnectionTimeout()).setConnectionRequestTimeout(this.getConnectionTimeout()).setSocketTimeout(this.getConnectionTimeout()).setRedirectsEnabled(false).setProxy(proxy).build();
               } else {
                  this.requestConfig = RequestConfig.custom().setConnectTimeout(this.getConnectionTimeout()).setConnectionRequestTimeout(this.getConnectionTimeout()).setSocketTimeout(this.getConnectionTimeout()).setRedirectsEnabled(false).build();
               }

               this.httpAuth = conf.get("ws.http.authentication", "none");
               if (!VALID_HTTP_AUTHENTICATIONS.contains(this.getHttpAuth())) {
                  throw new RuntimeException("Invalid HTTP authentication: " + this.getHttpAuth());
               } else {
                  this.httpAuthUser = conf.get("ws.http.authentication.user", null);
                  this.httpAuthPassword = conf.get("ws.http.authentication.password", null);
                  if (!this.getHttpAuth().equals("none") && (this.getHttpAuthUser() == null || this.getHttpAuthPassword() == null)) {
                     throw new RuntimeException(Utils.format("HTTP authentication '{}' requires the HTTP Auth user and password properties set", new Object[]{this.getHttpAuth()}));
                  } else {
                     UsernamePasswordCredentials credentials;
                     HttpHost targetHost;
                     switch (this.httpAuth) {
                        case "none":
                        default:
                           break;
                        case "basic":
                           credentials = new UsernamePasswordCredentials(this.getHttpAuthUser(), this.getHttpAuthPassword());
                           targetHost = new HttpHost(this.getUrl());
                           this.credentialsProvider = new BasicCredentialsProvider();
                           this.credentialsProvider.setCredentials(AuthScope.ANY, credentials);
                           this.authCache = new BasicAuthCache();
                           this.getAuthCache().put(targetHost, new BasicScheme());
                           break;
                        case "digest":
                           credentials = new UsernamePasswordCredentials(this.getHttpAuthUser(), this.getHttpAuthPassword());
                           targetHost = new HttpHost(this.getUrl());
                           this.credentialsProvider = new BasicCredentialsProvider();
                           this.credentialsProvider.setCredentials(AuthScope.ANY, credentials);
                           this.authCache = new BasicAuthCache();
                           this.getAuthCache().put(targetHost, new DigestScheme());
                     }

                     this.httpClientBuilder = HttpClients.custom().setConnectionManager(this.getConnectionManager()).setDefaultRequestConfig(this.getRequestConfig()).disableCookieManagement();
                     this.httpClient = this.getHttpClientBuilder().build();
                  }
               }
            }
         }
      } catch (Exception var11) {
         throw new RuntimeException(var11);
      }
   }

   @VisibleForTesting
   protected SSLConnectionSocketFactory createSSLConnectionSocketFactory(Configuration conf) throws Exception {
      SSLConnectionSocketFactory sslConnectionSocketFactory = null;
      File keyStoreFile = this.getFile(conf.get("ws.keystoreFile", ""));
      String keyStorePassword = conf.get("ws.keystorePassword", "");
      String keyPassword = conf.get("ws.keyPassword", "");
      File trustStoreFile = this.getFile(conf.get("ws.truststoreFile", ""));
      String trustStorePassword = conf.get("ws.truststorePassword", "");
      List list = Splitter.on(",").trimResults().omitEmptyStrings().splitToList(conf.get("ws.supportedProtocols", "TLSv1.2"));
      String[] supportedProtocols = (String[])list.toArray(new String[list.size()]);
      HostnameVerifier hostnameVerifier = SSLConnectionSocketFactory.getDefaultHostnameVerifier();
      if (conf.get("ws.hostnameVerifier.skip", false)) {
         hostnameVerifier = new NoopHostnameVerifier();
      }

      SSLContextBuilder sslContextBuilder = null;
      if (keyStoreFile != null) {
         sslContextBuilder = SSLContexts.custom().loadKeyMaterial(keyStoreFile, keyStorePassword.toCharArray(), keyPassword.toCharArray());
      }

      if (trustStoreFile != null) {
         if (sslContextBuilder == null) {
            sslContextBuilder = SSLContexts.custom();
         }

         sslContextBuilder.loadTrustMaterial(trustStoreFile, trustStorePassword.toCharArray());
      }

      SSLContext sslContext = null;
      if (sslContextBuilder != null) {
         sslContext = sslContextBuilder.build();
      } else {
         sslContext = SSLContexts.createDefault();
         LOG.info("Creating SSLContext using JVM default trust material");
      }

      LOG.info("CyberArk CredentialStore configured with SSL. Keystore={}, TrustStore={}, Protocols={}, HostNameVerifier={}", new Object[]{keyStoreFile, trustStoreFile, supportedProtocols, hostnameVerifier.getClass().getSimpleName()});
      sslConnectionSocketFactory = new SSLConnectionSocketFactory(sslContext, supportedProtocols, (String[])null, (HostnameVerifier)hostnameVerifier);
      return sslConnectionSocketFactory;
   }

   @VisibleForTesting
   protected Configuration getConfig() {
      return this.config;
   }

   @VisibleForTesting
   protected String getUrl() {
      return this.cyberArkUrl;
   }

   @VisibleForTesting
   protected String getAppId() {
      return this.appId;
   }

   @VisibleForTesting
   protected String getSeparator() {
      return this.separator;
   }

   @VisibleForTesting
   protected int getConnectionTimeout() {
      return this.connectTimeout;
   }

   @VisibleForTesting
   protected String getHttpAuth() {
      return this.httpAuth;
   }

   @VisibleForTesting
   protected String getHttpAuthUser() {
      return this.httpAuthUser;
   }

   @VisibleForTesting
   protected String getHttpAuthPassword() {
      return this.httpAuthPassword;
   }

   @VisibleForTesting
   protected SSLConnectionSocketFactory getSslConnectionSocketFactory() {
      return this.sslConnectionSocketFactory;
   }

   @VisibleForTesting
   protected PoolingHttpClientConnectionManager getConnectionManager() {
      return this.connectionManager;
   }

   @VisibleForTesting
   protected RequestConfig getRequestConfig() {
      return this.requestConfig;
   }

   @VisibleForTesting
   protected CredentialsProvider getCredentialsProvider() {
      return this.credentialsProvider;
   }

   @VisibleForTesting
   public AuthCache getAuthCache() {
      return this.authCache;
   }

   @VisibleForTesting
   protected HttpClientBuilder getHttpClientBuilder() {
      return this.httpClientBuilder;
   }

   @VisibleForTesting
   protected CloseableHttpClient getHttpClient() {
      return this.httpClient;
   }

   @VisibleForTesting
   protected HttpGet createRequest(String safe, String folder, String object, Map options) throws URISyntaxException {
      URIBuilder uriBuilder = (new URIBuilder(this.getUrl())).addParameter("AppID", this.getAppId()).addParameter("Safe", safe);
      if (!folder.isEmpty()) {
         uriBuilder.addParameter("Folder", folder);
      }

      uriBuilder.addParameter("Object", object);
      Iterator var6 = options.entrySet().iterator();

      while(var6.hasNext()) {
         Map.Entry entry = (Map.Entry)var6.next();
         uriBuilder.addParameter((String)entry.getKey(), (String)entry.getValue());
      }

      uriBuilder.addParameter("FailRequestOnPasswordChange", "true");
      return new HttpGet(uriBuilder.build());
   }

   @VisibleForTesting
   protected String[] decodeName(String name, String separator) {
      String[] splits = name.split(separator);
      if (splits.length < 3) {
         throw new RuntimeException();
      } else {
         return splits;
      }
   }

   public String fetch(String group, String name, Map options) throws StageException {
      Map options = new HashMap(options);
      String separator = this.getSeparator();
      if (options.containsKey("separator")) {
         separator = (String)options.get("separator");
         options.remove("separator");
      }

      if (!options.containsKey("ConnectionTimeout")) {
         options.put("ConnectionTimeout", Long.toString((long)this.getConnectionTimeout()));
      }

      String[] splits = this.decodeName(name, separator);

      HttpGet httpGet;
      try {
         httpGet = this.createRequest(splits[0], splits[1], splits[2], options);
      } catch (Exception var17) {
         throw new StageException(Errors.CYBERARCK_003, new Object[]{this.config.getId(), this.getUrl(), var17});
      }

      HttpClientContext httpClientContext = HttpClientContext.create();
      if (this.getCredentialsProvider() != null) {
         httpClientContext.setCredentialsProvider(this.getCredentialsProvider());
         httpClientContext.setAuthCache(this.getAuthCache());
      }

      try {
         CloseableHttpResponse response = this.getHttpClient().execute(httpGet, httpClientContext);

         String cyberArkErrorMessage;
         try {
            String key;
            if (response.getStatusLine().getStatusCode() != 200) {
               int code = response.getStatusLine().getStatusCode();
               key = response.getStatusLine().getReasonPhrase();
               String cyberArkErrorCode = null;
               cyberArkErrorMessage = null;
               Header header = response.getFirstHeader("Content-Type");
               if (header != null && header.getValue().startsWith("application/json")) {
                  try {
                     Map map = (Map)OBJECT_MAPPER.readValue(response.getEntity().getContent(), Map.class);
                     cyberArkErrorCode = (String)map.get("ErrorCode");
                     cyberArkErrorMessage = (String)map.get("ErrorMsg");
                  } catch (Exception var16) {
                     cyberArkErrorCode = "*none*";
                     cyberArkErrorMessage = "*none*";
                  }
               }

               throw new StageException(Errors.CYBERARCK_004, new Object[]{this.config.getId(), this.getUrl(), code, key, cyberArkErrorCode, cyberArkErrorMessage});
            }

            Map map = (Map)OBJECT_MAPPER.readValue(response.getEntity().getContent(), Map.class);
            key = "Content";
            if (splits.length > 3) {
               key = splits[3];
            }

            Object value = map.get(key);
            cyberArkErrorMessage = value == null ? null : value.toString();
         } catch (Throwable var18) {
            if (response != null) {
               try {
                  response.close();
               } catch (Throwable var15) {
                  var18.addSuppressed(var15);
               }
            }

            throw var18;
         }

         if (response != null) {
            response.close();
         }

         return cyberArkErrorMessage;
      } catch (Exception var19) {
         throw new StageException(Errors.CYBERARCK_003, new Object[]{this.config.getId(), this.getUrl(), var19});
      }
   }

   public void destroy() {
      if (this.getHttpClient() != null) {
         try {
            this.getHttpClient().close();
         } catch (IOException var2) {
         }

         this.httpClient = null;
      }

   }
}
