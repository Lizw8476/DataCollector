package com.streamsets.datacollector.event.handler.remote;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.event.client.impl.MovedDpmJerseyClientFilter;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.security.AddOnsJson;
import com.streamsets.datacollector.tunneling.TunnelingRequest;
import com.streamsets.datacollector.tunneling.TunnelingResponse;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.lib.security.http.DpmClientInfo;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.ByteBuffer;
import java.util.Base64;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import javax.ws.rs.client.Client;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.Entity;
import javax.ws.rs.client.Invocation;
import javax.ws.rs.client.WebTarget;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.MultivaluedHashMap;
import javax.ws.rs.core.Response;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.eclipse.jetty.client.HttpProxy;
import org.eclipse.jetty.client.Origin;
import org.eclipse.jetty.client.ProxyConfiguration;
import org.eclipse.jetty.client.Socks4Proxy;
import org.eclipse.jetty.client.util.BasicAuthentication;
import org.eclipse.jetty.http.HttpHeader;
import org.eclipse.jetty.util.HostPort;
import org.eclipse.jetty.util.ssl.SslContextFactory;
import org.eclipse.jetty.websocket.api.Session;
import org.eclipse.jetty.websocket.api.annotations.OnWebSocketClose;
import org.eclipse.jetty.websocket.api.annotations.OnWebSocketConnect;
import org.eclipse.jetty.websocket.api.annotations.OnWebSocketError;
import org.eclipse.jetty.websocket.api.annotations.OnWebSocketMessage;
import org.eclipse.jetty.websocket.api.annotations.WebSocket;
import org.eclipse.jetty.websocket.api.extensions.ExtensionConfig;
import org.eclipse.jetty.websocket.client.ClientUpgradeRequest;
import org.eclipse.jetty.websocket.client.WebSocketClient;
import org.glassfish.jersey.client.ClientConfig;
import org.glassfish.jersey.client.filter.CsrfProtectionFilter;
import org.glassfish.jersey.media.multipart.FormDataMultiPart;
import org.glassfish.jersey.media.multipart.MultiPartFeature;
import org.glassfish.jersey.media.multipart.file.StreamDataBodyPart;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@WebSocket
public class WebSocketToRestDispatcher {
   private static final Logger LOG = LoggerFactory.getLogger(WebSocketToRestDispatcher.class);
   public static final String TUNNELING_ENABLED_CONFIG = "dpm.tunneling.enabled";
   public static final boolean TUNNELING_ENABLED_CONFIG_DEFAULT = true;
   static final String TUNNELING_PING_INTERVAL_CONFIG = "dpm.tunneling.ping.interval.secs";
   static final long TUNNELING_PING_INTERVAL_CONFIG_DEFAULT = 120L;
   static final String TUNNELING_MAX_MESSAGE_SIZE_CONFIG = "dpm.tunneling.websocket.maxMessageSize";
   static final String TUNNELING_APP_NAME = "tunneling";
   static final String AVAILABLE_ADD_ONS_ENDPOINT = "security/rest/v1/currentUser/availableAddOns";
   static final String TUNNELING_CONNECT_ENDPOINT = "tunneling/rest/v1/connect";
   static final String TUNNELING_HTTP_RESPONSE_ENDPOINT = "tunneling/rest/engineResponse/{}/{}";
   private static final String PER_MESSAGE_DEFLATE = "permessage-deflate";
   private static final String PING_MESSAGE = "ping";
   private static final String ATTACHMENT = "attachment";
   public static final String HTTPS_PROXY_HOST = "https.proxyHost";
   public static final String HTTPS_PROXY_PORT = "https.proxyPort";
   public static final int HTTPS_DEFAULT_PORT = 443;
   public static final String HTTP_PROXY_HOST = "http.proxyHost";
   public static final String HTTP_PROXY_PORT = "http.proxyPort";
   public static final int HTTP_DEFAULT_PORT = 80;
   public static final String HTTP_NON_PROXY_HOSTS = "http.nonProxyHosts";
   public static final String SOCKS_PROXY_HOST = "socksProxyHost";
   public static final String SOCKS_PROXY_PORT = "socksProxyPort";
   public static final int SOCKS_DEFAULT_PORT = 1080;
   public static final String PROXY_DEFAULT_SCHEME = "http";
   public static final String HTTP_PROXY_USER = "http.proxyUser";
   public static final String HTTP_PROXY_PASSWORD = "http.proxyPassword";
   public static final String HTTP_PROXY_SCHEME = "http.proxyScheme";
   public static final String HTTPS_PROXY_USER = "https.proxyUser";
   public static final String HTTPS_PROXY_PASSWORD = "https.proxyPassword";
   public static final String HTTPS_PROXY_SCHEME = "https.proxyScheme";
   private static final String PREVIEW_SERVER_FAILED_MESSAGE = "Preview failed due an internal server error. Please retry again";
   private final Configuration conf;
   private final RuntimeInfo runtimeInfo;
   private final SafeScheduledExecutorService executorService;
   private final int maxMessageSize;
   private WebSocketClient webSocketClient;
   private Client httpClient;
   private Session wsSession = null;
   private boolean connectingToTunnelingApp = false;

   public WebSocketToRestDispatcher(Configuration configuration, RuntimeInfo runtimeInfo, SafeScheduledExecutorService executorService) {
      this.conf = configuration;
      this.runtimeInfo = runtimeInfo;
      this.executorService = executorService;
      this.maxMessageSize = this.conf.get("dpm.tunneling.websocket.maxMessageSize", 52428800);
   }

   DpmClientInfo getDpmClientInfo() {
      return (DpmClientInfo)this.runtimeInfo.getAttribute(DpmClientInfo.RUNTIME_INFO_ATTRIBUTE_KEY);
   }

   public void runTask() {
      if (this.isTunnelingEnabled()) {
         LOG.info("Connecting to the Control Hub Tunneling application to establish a WebSocket session for Control Hub UI to engine communication.");

         try {
            this.httpClient = (Client)ClientBuilder.newClient().property("jersey.config.client.suppressHttpComplianceValidation", true);
            boolean connected = this.connectToControlHubTunnelingApp(false);
            if (connected) {
               LOG.info(ContainerError.CONTAINER_01800.getMessage(), this.getDpmClientInfo().getDpmBaseUrl());
               System.out.println(Utils.format(ContainerError.CONTAINER_01800.getMessage(), new Object[]{this.getDpmClientInfo().getDpmBaseUrl()}));
            }

            long interval = this.conf.get("dpm.tunneling.ping.interval.secs", 120L);
            this.executorService.scheduleAtFixedRate(this::sendPing, interval, interval, TimeUnit.SECONDS);
         } catch (Exception var4) {
            LOG.error(var4.getMessage(), var4);
         }
      }

   }

   @VisibleForTesting
   void addHttpProxy(WebSocketClient client, String host, int port, String httpNonProxyHosts, String proxyUserName, String proxyPassword, String proxyScheme) {
      ProxyConfiguration.Proxy proxy = new NonProxyHostHandlingHttpProxy(new Origin.Address(host, port));
      if (StringUtils.isNotBlank(httpNonProxyHosts)) {
         proxy.getExcludedAddresses().add(httpNonProxyHosts);
      }

      if (client.getHttpClient() != null) {
         LOG.info("Configuring Http client of websocket with http proxy {}", proxy);
         client.getHttpClient().getProxyConfiguration().getProxies().add(proxy);
         this.addProxyAuth(client, proxyUserName, proxyPassword, proxyScheme, proxy);
      }

   }

   @VisibleForTesting
   void addSocksProxy(WebSocketClient client, String host, int port) {
      ProxyConfiguration.Proxy proxy = new Socks4Proxy(new Origin.Address(host, port), false);
      if (client.getHttpClient() != null) {
         LOG.info("Configuring Http client of websocket with socks4 proxy {}", proxy);
         client.getHttpClient().getProxyConfiguration().getProxies().add(proxy);
      }

   }

   void addProxyAuth(WebSocketClient client, String proxyUserName, String proxyPassword, String proxyScheme, ProxyConfiguration.Proxy proxy) {
      if (StringUtils.isNotBlank(proxyUserName) && StringUtils.isNotBlank(proxyPassword)) {
         try {
            URI proxyURI = new URI(proxyScheme, null, proxy.getURI().getHost(), proxy.getURI().getPort(), null, null, null);
            client.getHttpClient().getAuthenticationStore().addAuthenticationResult(new BasicAuthentication.BasicResult(proxyURI, HttpHeader.PROXY_AUTHORIZATION, proxyUserName, proxyPassword));
         } catch (URISyntaxException var7) {
            LOG.error("URI could not be constructed", var7);
            throw new RuntimeException(var7);
         }
      }

   }

   @VisibleForTesting
   void checkAndConfigureProxyFromSystemProperties(WebSocketClient client) {
      String httpNonProxyHosts = this.getSystemProperty("http.nonProxyHosts");
      String httpsProxyHost = this.getSystemProperty("https.proxyHost");
      int httpsProxyPort = this.getSystemPropertyIntegerOrDefault("https.proxyPort", 443);
      String httpProxyHost;
      String socks4ProxyHost;
      if (StringUtils.isNotBlank(httpsProxyHost)) {
         httpProxyHost = this.getSystemProperty("https.proxyUser");
         String httpsProxyPassword = this.getSystemProperty("https.proxyPassword");
         socks4ProxyHost = this.getSystemPropertyOrDefault("https.proxyScheme", "http");
         this.addHttpProxy(client, httpsProxyHost, httpsProxyPort, httpNonProxyHosts, httpProxyHost, httpsProxyPassword, socks4ProxyHost);
      }

      httpProxyHost = this.getSystemProperty("http.proxyHost");
      int httpProxyPort = this.getSystemPropertyIntegerOrDefault("http.proxyPort", 80);
      if (StringUtils.isNotBlank(httpProxyHost)) {
         socks4ProxyHost = this.getSystemProperty("http.proxyUser");
         String httpProxyPassword = this.getSystemProperty("http.proxyPassword");
         String httpProxyScheme = this.getSystemPropertyOrDefault("http.proxyScheme", "http");
         this.addHttpProxy(client, httpProxyHost, httpProxyPort, httpNonProxyHosts, socks4ProxyHost, httpProxyPassword, httpProxyScheme);
      }

      socks4ProxyHost = this.getSystemProperty("socksProxyHost");
      int socks4ProxyPort = this.getSystemPropertyIntegerOrDefault("socksProxyPort", 1080);
      if (StringUtils.isNotBlank(socks4ProxyHost)) {
         this.addSocksProxy(client, socks4ProxyHost, socks4ProxyPort);
      }

   }

   @VisibleForTesting
   int getSystemPropertyIntegerOrDefault(String property, int def) {
      return Integer.getInteger(property, def);
   }

   @VisibleForTesting
   String getSystemProperty(String property) {
      return System.getProperty(property);
   }

   @VisibleForTesting
   String getSystemPropertyOrDefault(String property, String def) {
      return System.getProperty(property, def);
   }

   private boolean connectToControlHubTunnelingApp(boolean pingSch) {
      if (this.webSocketClient != null) {
         try {
            this.webSocketClient.stop();
         } catch (Exception var11) {
            LOG.error(ContainerError.CONTAINER_01802.getMessage(), var11.getMessage(), var11);
         }
      }

      boolean var3;
      try {
         LOG.info("Connecting/reConnecting to the Control Hub Tunneling application");
         this.connectingToTunnelingApp = true;
         this.wsSession = null;
         if (pingSch) {
            this.isTunnelingEnabled();
         }

         String webSocketConnectUrl = this.getDpmClientInfo().getDpmBaseUrl().replaceFirst("http", "ws") + "tunneling/rest/v1/connect";
         URI webSocketUri = new URI(webSocketConnectUrl);
         ClientUpgradeRequest request = new ClientUpgradeRequest();
         request.addExtensions(new ExtensionConfig[]{ExtensionConfig.parse("permessage-deflate")});
         request.setHeader("X-Requested-By", "SDC");
         request.setHeader("X-SS-Engine-Id", this.runtimeInfo.getId());
         Iterator var5 = this.getDpmClientInfo().getHeaders().entrySet().iterator();

         while(var5.hasNext()) {
            Map.Entry header = (Map.Entry)var5.next();
            request.setHeader((String)header.getKey(), ((String)header.getValue()).trim());
         }

         this.webSocketClient = new WebSocketClient();
         this.webSocketClient.getPolicy().setMaxBinaryMessageSize(this.maxMessageSize);
         this.checkAndConfigureProxyFromSystemProperties(this.webSocketClient);
         this.webSocketClient.start();
         this.webSocketClient.connect(this, webSocketUri, request).get();
         LOG.info("Successfully connected/reConnected to the Control Hub Tunneling application");
         boolean var15 = true;
         return var15;
      } catch (Exception var12) {
         LOG.error(ContainerError.CONTAINER_01801.getMessage(), var12.getMessage(), var12);
         var3 = false;
      } finally {
         this.connectingToTunnelingApp = false;
      }

      return var3;
   }

   @OnWebSocketConnect
   public void onConnect(Session session) {
      LOG.debug("onConnect: {}", session);
      this.wsSession = session;
   }

   @OnWebSocketClose
   public void onClose(int statusCode, String reason) {
      LOG.debug("onClose: {}: {}", statusCode, reason);
   }

   @OnWebSocketError
   public void onError(Throwable cause) {
      LOG.error("onError: {}", cause.getMessage(), cause);
   }

   @OnWebSocketMessage
   public void onMessage(String message) {
      LOG.debug("onMessage string: {}", message);
   }

   @OnWebSocketMessage
   public void onMessage(byte[] payload, int offset, int len) {
      try {
         TunnelingRequest tRequest = (TunnelingRequest)ObjectMapperFactory.get().readValue(payload, offset, len, TunnelingRequest.class);
         if (tRequest != null && tRequest.getPath() != null) {
            Response response = null;
            Object data = null;
            TunnelingResponse tResponse = new TunnelingResponse();
            tResponse.setId(tRequest.getId());
            boolean previewResquest = tRequest.getPath().contains("/preview/");

            try {
               try {
                  response = this.proxyRequest(tRequest);
               } catch (Exception var19) {
                  LOG.error(var19.getMessage(), var19);
                  data = var19.getMessage();
                  tResponse.setStatus(500);
               }

               String contentDisposition;
               if (response != null) {
                  String contentType = response.getHeaderString("Content-Type");
                  contentDisposition = response.getHeaderString("Content-Disposition");
                  Map responseHeaders = new HashMap();
                  Iterator var12 = response.getHeaders().keySet().iterator();

                  while(var12.hasNext()) {
                     String headerName = (String)var12.next();
                     responseHeaders.put(headerName, (List)response.getHeaders().get(headerName));
                  }

                  tResponse.setStatus(response.getStatus());
                  tResponse.setHeaders(responseHeaders);

                  try {
                     if (contentDisposition != null && contentDisposition.contains("attachment")) {
                        this.sendResponseThroughHttp(tRequest, tResponse, response);
                        return;
                     }

                     if (contentType == null || !contentType.contains("text/plain") && !contentType.contains("text/html")) {
                        data = response.readEntity(Object.class);
                     } else {
                        data = response.readEntity(String.class);
                     }
                  } catch (Exception var20) {
                     LOG.error(var20.getMessage(), var20);
                     data = var20.getMessage();
                     tResponse.setStatus(500);
                  }

                  if (response.getStatus() != 200 && previewResquest) {
                     LOG.info("Failed request data: {}", data.toString());
                     data = "Preview failed due an internal server error. Please retry again";
                  }
               }

               tResponse.setPayload(data);
               byte[] bytes = ObjectMapperFactory.get().writeValueAsBytes(tResponse);
               if (bytes.length >= this.maxMessageSize) {
                  contentDisposition = Utils.format(ContainerError.CONTAINER_01807.getMessage(), new Object[]{FileUtils.byteCountToDisplaySize((long)bytes.length), FileUtils.byteCountToDisplaySize((long)this.maxMessageSize), tRequest.getPath()});
                  LOG.error(contentDisposition);
                  tResponse.setPayload(contentDisposition);
                  tResponse.setStatus(500);
                  bytes = ObjectMapperFactory.get().writeValueAsBytes(tResponse);
               }

               LOG.debug("Serving: {} {}, status: {}", new Object[]{tRequest.getMethod(), tRequest.getPath(), tResponse.getStatus()});
               this.wsSession.getRemote().sendBytesByFuture(ByteBuffer.wrap(bytes));
               return;
            } finally {
               if (response != null) {
                  response.close();
               }

            }
         }
      } catch (Exception var22) {
         LOG.error(var22.getMessage(), var22);
      }

   }

   private void sendResponseThroughHttp(TunnelingRequest tRequest, TunnelingResponse tResponse, Response response) {
      try {
         String responseThroughHttpUrl = this.getDpmClientInfo().getDpmBaseUrl() + Utils.format("tunneling/rest/engineResponse/{}/{}", new Object[]{this.runtimeInfo.getId(), tResponse.getId()});
         if (tRequest.getQueryString() != null) {
            responseThroughHttpUrl = responseThroughHttpUrl + "?" + tRequest.getQueryString();
         }

         WebTarget webTarget = this.httpClient.target(responseThroughHttpUrl);
         MultivaluedHashMap multivaluedHashMap = new MultivaluedHashMap();
         Iterator var7 = tResponse.getHeaders().entrySet().iterator();

         Map.Entry header;
         while(var7.hasNext()) {
            header = (Map.Entry)var7.next();
            multivaluedHashMap.addAll((String)header.getKey(), (List)header.getValue());
         }

         var7 = this.getDpmClientInfo().getHeaders().entrySet().iterator();

         while(var7.hasNext()) {
            header = (Map.Entry)var7.next();
            multivaluedHashMap.addAll((String)header.getKey(), new Object[]{header.getValue()});
         }

         multivaluedHashMap.add("X-Requested-By", "SDC");
         webTarget.request().headers(multivaluedHashMap).post(Entity.entity((InputStream)response.readEntity(InputStream.class), MediaType.APPLICATION_OCTET_STREAM_TYPE));
      } catch (Throwable var9) {
         LOG.error(var9.getMessage(), var9);
      }

   }

   private Response proxyRequest(TunnelingRequest request) throws IOException {
      String url = this.runtimeInfo.getOriginalHttpUrl() + "/";
      if (request.getPath() != null) {
         url = url + request.getPath();
      }

      if (request.getQueryString() != null) {
         url = url + "?" + request.getQueryString();
      }

      MultivaluedHashMap multivaluedHashMap = new MultivaluedHashMap();
      Iterator var4 = request.getHeaders().entrySet().iterator();

      while(var4.hasNext()) {
         Map.Entry entry = (Map.Entry)var4.next();
         multivaluedHashMap.addAll((String)entry.getKey(), (List)entry.getValue());
      }

      WebTarget webTarget = this.httpClient.target(url);
      if (request.getMediaType().equals("multipart/form-data") && request.getHeaders().containsKey("X-SS-Uploaded-File-Name") && request.getPayload() != null && request.getPayload() instanceof String) {
         String fileName = (String)((List)request.getHeaders().get("X-SS-Uploaded-File-Name")).get(0);
         byte[] uploadedFileBytes = Base64.getDecoder().decode((String)request.getPayload());
         StreamDataBodyPart bodyPart = new StreamDataBodyPart("file", new ByteArrayInputStream(uploadedFileBytes), fileName);
         FormDataMultiPart formDataMultiPart = new FormDataMultiPart();

         Response var10;
         try {
            FormDataMultiPart multipart = (FormDataMultiPart)formDataMultiPart.bodyPart(bodyPart);
            var10 = ((WebTarget)webTarget.register(MultiPartFeature.class)).request().headers(multivaluedHashMap).method(request.getMethod(), Entity.entity(multipart, multipart.getMediaType()));
         } catch (Throwable var12) {
            try {
               formDataMultiPart.close();
            } catch (Throwable var11) {
               var12.addSuppressed(var11);
            }

            throw var12;
         }

         formDataMultiPart.close();
         return var10;
      } else if (request.getMediaType().equals("text/plain") && request.getPayload() != null && request.getPayload() instanceof String) {
         return webTarget.request().headers(multivaluedHashMap).method(request.getMethod(), Entity.text(request.getPayload()));
      } else {
         return request.getPayload() != null ? webTarget.request().headers(multivaluedHashMap).method(request.getMethod(), Entity.entity(request.getPayload(), request.getMediaType())) : webTarget.request().headers(multivaluedHashMap).method(request.getMethod());
      }
   }

   private void sendPing() {
      if (this.wsSession != null && this.wsSession.isOpen()) {
         try {
            this.wsSession.getRemote().sendString("ping");
         } catch (IOException var2) {
            LOG.error(ContainerError.CONTAINER_01803.getMessage(), var2.getMessage(), var2);
         }
      } else if (!this.connectingToTunnelingApp) {
         LOG.warn(ContainerError.CONTAINER_01804.getMessage());
         this.connectToControlHubTunnelingApp(true);
      } else {
         LOG.warn(ContainerError.CONTAINER_01806.getMessage());
      }

   }

   public void stopTask() {
      if (this.webSocketClient != null) {
         try {
            this.webSocketClient.stop();
         } catch (Exception var2) {
            LOG.error(ContainerError.CONTAINER_01802.getMessage(), var2.getMessage(), var2);
         }
      }

   }

   @VisibleForTesting
   boolean isTunnelingEnabled() {
      boolean enabled = this.conf.get("dpm.tunneling.enabled", true);
      if (enabled) {
         Response response = null;

         boolean var4;
         try {
            DpmClientInfo clientInfo = this.getDpmClientInfo();
            ClientConfig clientConfig = new ClientConfig();
            clientConfig.register(new MovedDpmJerseyClientFilter(clientInfo));
            clientConfig.register(new CsrfProtectionFilter("CSRF"));
            Client client = ClientBuilder.newClient(clientConfig);
            String url = clientInfo.getDpmBaseUrl() + "security/rest/v1/currentUser/availableAddOns";
            WebTarget target = client.target(url);
            Invocation.Builder builder = target.request();

            Map.Entry entry;
            for(Iterator var9 = clientInfo.getHeaders().entrySet().iterator(); var9.hasNext(); builder = builder.header((String)entry.getKey(), ((String)entry.getValue()).trim())) {
               entry = (Map.Entry)var9.next();
            }

            builder.header("X-Requested-By", "SDC");
            response = builder.get();
            AddOnsJson availableAddOns = (AddOnsJson)response.readEntity(AddOnsJson.class);
            if (availableAddOns != null && availableAddOns.getEnabled() != null) {
               enabled = availableAddOns.getEnabled().contains("tunneling");
               return enabled;
            }

            enabled = false;
            return enabled;
         } catch (Exception var14) {
            LOG.warn(ContainerError.CONTAINER_01805.getMessage(), var14.getMessage(), var14);
            var4 = false;
         } finally {
            if (response != null) {
               response.close();
            }

         }

         return var4;
      } else {
         return enabled;
      }
   }

   static class NonProxyHostHandlingHttpProxy extends HttpProxy {
      protected NonProxyHostHandlingHttpProxy(Origin.Address address) {
         super(address.getHost(), address.getPort());
      }

      protected NonProxyHostHandlingHttpProxy(Origin.Address address, SslContextFactory.Client sslContextFactory) {
         super(address, sslContextFactory);
      }

      private boolean matches(Origin.Address address, String pattern) {
         HostPort hostPort = new HostPort(pattern);
         String host = hostPort.getHost();
         int port = hostPort.getPort();
         return host.equalsIgnoreCase(address.getHost()) && (port <= 0 || port == address.getPort());
      }

      private boolean regexMatches(Origin.Address address, String patternString) {
         if (!patternString.contains("|") && !patternString.contains("*")) {
            return this.matches(address, patternString);
         } else {
            patternString = patternString.replaceAll("\\.", "\\\\.");
            patternString = patternString.replaceAll("\\*", ".*");
            Pattern pattern = Pattern.compile(patternString, 2);
            WebSocketToRestDispatcher.LOG.trace("Address: {}, Pattern String: {}", address, patternString);
            return pattern.matcher(address.getHost()).matches();
         }
      }

      public boolean matches(Origin origin) {
         if (this.getAddress().equals(origin.getAddress())) {
            return false;
         } else {
            boolean result = this.getIncludedAddresses().isEmpty();
            Origin.Address address = origin.getAddress();
            Iterator var4 = this.getIncludedAddresses().iterator();

            String excluded;
            while(var4.hasNext()) {
               excluded = (String)var4.next();
               if (this.matches(address, excluded)) {
                  result = true;
                  break;
               }
            }

            var4 = this.getExcludedAddresses().iterator();

            while(var4.hasNext()) {
               excluded = (String)var4.next();
               if (this.regexMatches(address, excluded)) {
                  result = false;
                  break;
               }
            }

            return result;
         }
      }
   }
}
