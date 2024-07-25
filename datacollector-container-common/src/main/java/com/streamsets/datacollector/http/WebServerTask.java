package com.streamsets.datacollector.http;

import com.codahale.metrics.jetty9.InstrumentedHandler;
import com.codahale.metrics.jetty9.InstrumentedQueuedThreadPool;
import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.streamsets.datacollector.activation.Activation;
import com.streamsets.datacollector.activation.ActivationAuthenticator;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.masking.PIIMasker;
import com.streamsets.datacollector.restapi.WebServerAgentCondition;
import com.streamsets.datacollector.task.AbstractTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.lib.security.RegistrationResponseJson;
import com.streamsets.lib.security.http.DisconnectedSSOManager;
import com.streamsets.lib.security.http.DisconnectedSSOService;
import com.streamsets.lib.security.http.DpmClientInfo;
import com.streamsets.lib.security.http.FailoverSSOService;
import com.streamsets.lib.security.http.LimitedMethodServer;
import com.streamsets.lib.security.http.ProxySSOService;
import com.streamsets.lib.security.http.RegistrationResponseDelegate;
import com.streamsets.lib.security.http.RemoteSSOService;
import com.streamsets.lib.security.http.SSOAuthenticator;
import com.streamsets.lib.security.http.SSOService;
import com.streamsets.lib.security.http.SSOUtils;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.File;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URL;
import java.net.UnknownHostException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.attribute.PosixFilePermission;
import java.security.Principal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.security.auth.Subject;
import javax.security.auth.login.AppConfigurationEntry;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.eclipse.jetty.alpn.server.ALPNServerConnectionFactory;
import org.eclipse.jetty.http.HttpVersion;
import org.eclipse.jetty.http2.HTTP2Cipher;
import org.eclipse.jetty.http2.server.HTTP2ServerConnectionFactory;
import org.eclipse.jetty.jaas.JAASLoginService;
import org.eclipse.jetty.rewrite.RewriteCustomizer;
import org.eclipse.jetty.rewrite.handler.CompactPathRule;
import org.eclipse.jetty.rewrite.handler.RewriteHandler;
import org.eclipse.jetty.rewrite.handler.RewriteRegexRule;
import org.eclipse.jetty.security.Authenticator;
import org.eclipse.jetty.security.ConstraintMapping;
import org.eclipse.jetty.security.ConstraintSecurityHandler;
import org.eclipse.jetty.security.DefaultIdentityService;
import org.eclipse.jetty.security.DefaultUserIdentity;
import org.eclipse.jetty.security.LoginService;
import org.eclipse.jetty.security.SecurityHandler;
import org.eclipse.jetty.security.authentication.BasicAuthenticator;
import org.eclipse.jetty.security.authentication.DigestAuthenticator;
import org.eclipse.jetty.security.authentication.FormAuthenticator;
import org.eclipse.jetty.server.ConnectionFactory;
import org.eclipse.jetty.server.Connector;
import org.eclipse.jetty.server.ForwardedRequestCustomizer;
import org.eclipse.jetty.server.Handler;
import org.eclipse.jetty.server.HttpConfiguration;
import org.eclipse.jetty.server.HttpConnectionFactory;
import org.eclipse.jetty.server.SecureRequestCustomizer;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.ServerConnector;
import org.eclipse.jetty.server.SslConnectionFactory;
import org.eclipse.jetty.server.UserIdentity;
import org.eclipse.jetty.server.handler.ContextHandlerCollection;
import org.eclipse.jetty.server.handler.HandlerCollection;
import org.eclipse.jetty.server.session.SessionHandler;
import org.eclipse.jetty.servlet.ServletContextHandler;
import org.eclipse.jetty.servlet.ServletHolder;
import org.eclipse.jetty.util.security.Constraint;
import org.eclipse.jetty.util.ssl.SslContextFactory;
import org.eclipse.jetty.util.thread.QueuedThreadPool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class WebServerTask extends AbstractTask implements RegistrationResponseDelegate {
   public static final String HTTP_BIND_HOST = "http.bindHost";
   private static final String HTTP_BIND_HOST_DEFAULT = "0.0.0.0";
   public static final String HTTP_MAX_THREADS = "http.maxThreads";
   private static final int HTTP_MAX_THREADS_DEFAULT = 200;
   public static final String HTTP_PORT_KEY = "http.port";
   private static final int HTTP_PORT_DEFAULT = 0;
   public static final String HTTPS_PORT_KEY = "https.port";
   public static final String HTTP2_ENABLE_KEY = "http2.enable";
   private static final int HTTPS_PORT_DEFAULT = -1;
   public static final String HTTPS_KEYSTORE_PATH_KEY = "https.keystore.path";
   private static final String HTTPS_KEYSTORE_PATH_DEFAULT = "keystore.jks";
   public static final String HTTPS_KEYSTORE_PASSWORD_KEY = "https.keystore.password";
   private static final String HTTPS_KEYSTORE_PASSWORD_DEFAULT = "${file(\"keystore-password.txt\")}";
   static final String HTTPS_TRUSTSTORE_PATH_KEY = "https.truststore.path";
   private static final String HTTPS_TRUSTSTORE_PATH_DEFAULT = null;
   private static final String HTTPS_TRUSTSTORE_PASSWORD_KEY = "https.truststore.password";
   private static final String HTTPS_TRUSTSTORE_PASSWORD_DEFAULT = null;
   public static final String HTTPS_REQUIRE_HSTS = "https.require.hsts";
   public static final String HTTP_SESSION_MAX_INACTIVE_INTERVAL_CONFIG = "http.session.max.inactive.interval";
   public static final int HTTP_SESSION_MAX_INACTIVE_INTERVAL_DEFAULT = 86400;
   public static final String HTTP_ENABLE_FORWARDED_REQUESTS_KEY = "http.enable.forwarded.requests";
   private static final boolean HTTP_ENABLE_FORWARDED_REQUESTS_DEFAULT = false;
   public static final String HTTP_ENABLE_REWRITE_COMPACT_PATH_KEY = "http.enable.rewrite.compact.path";
   private static final boolean HTTP_ENABLE_REWRITE_COMPACT_PATH_DEFAULT = false;
   public static final String AUTHENTICATION_KEY = "http.authentication";
   public static final String AUTHENTICATION_DEFAULT = "none";
   private static final String DIGEST_REALM_KEY = "http.digest.realm";
   private static final String REALM_POSIX_DEFAULT = "-realm";
   public static final String REALM_FILE_PERMISSION_CHECK = "http.realm.file.permission.check";
   private static final boolean REALM_FILE_PERMISSION_CHECK_DEFAULT = true;
   public static final String HTTP_AUTHENTICATION_LOGIN_MODULE = "http.authentication.login.module";
   public static final String FILE = "file";
   public static final String HTTP_AUTHENTICATION_LOGIN_MODULE_DEFAULT = "file";
   public static final String HTTP_AUTHENTICATION_LDAP_ROLE_MAPPING = "http.authentication.ldap.role.mapping";
   private static final String HTTP_AUTHENTICATION_LDAP_ROLE_MAPPING_DEFAULT = "";
   private static final String JSESSIONID_COOKIE = "JSESSIONID_";
   private static final Set<String> AUTHENTICATION_MODES = ImmutableSet.of("none", "digest", "basic", "form");
   private static final Logger LOG = LoggerFactory.getLogger(WebServerTask.class);
   public static final String LDAP_LOGIN_CONF = "ldap-login.conf";
   public static final String JAVA_SECURITY_AUTH_LOGIN_CONFIG = "java.security.auth.login.config";
   public static final String LDAP = "ldap";
   public static final String LDAP_LOGIN_MODULE_NAME = "ldap.login.module.name";
   public static final Set<String> LOGIN_MODULES = ImmutableSet.of("file", "ldap");
   public static final String SSO_SERVICES_ATTR = "ssoServices";
   private final String serverName;
   private final BuildInfo buildInfo;
   private final RuntimeInfo runtimeInfo;
   private final Configuration conf;
   private final Activation activation;
   private final Set<WebAppProvider> webAppProviders;
   private final Set<ContextConfigurator> contextConfigurators;
   private int port;
   private Server server;
   private HttpConfiguration httpConf;
   private Server redirector;
   private SessionHandler sessionHandler;
   Map<String, Set<String>> roleMapping;
   public static final Set<PosixFilePermission> OWNER_PERMISSIONS;
   private final List<Runnable> postStartRunnables;

   public WebServerTask(BuildInfo buildInfo, RuntimeInfo runtimeInfo, Configuration conf, Activation activation,
                        Set<ContextConfigurator> contextConfigurators,
                        Set<WebAppProvider> webAppProviders) {
      this("webserver", buildInfo, runtimeInfo, conf, activation, contextConfigurators, webAppProviders);
      LOG.info("in WebServerTask, {}/{}", contextConfigurators.size(), webAppProviders.size());
   }

   public WebServerTask(String serverName, BuildInfo buildInfo, RuntimeInfo runtimeInfo, Configuration conf, Activation activation,
                        Set<ContextConfigurator> contextConfigurators,
                        Set<WebAppProvider> webAppProviders) {
      super("webServer");
      this.httpConf = new HttpConfiguration();
      this.postStartRunnables = new ArrayList();
      this.serverName = serverName;
      this.buildInfo = buildInfo;
      this.runtimeInfo = runtimeInfo;
      this.conf = conf;
      this.activation = activation;
      this.webAppProviders = webAppProviders;
      this.contextConfigurators = contextConfigurators;
   }

   protected RuntimeInfo getRuntimeInfo() {
      return this.runtimeInfo;
   }

   protected Configuration getConfiguration() {
      return this.conf;
   }

   public void initTask() {
      this.checkValidPorts();
      synchronized(this.getRuntimeInfo()) {
         if (!this.getRuntimeInfo().hasAttribute("ssoServices")) {
            this.getRuntimeInfo().setAttribute("ssoServices", Collections.synchronizedList(new ArrayList()));
         }
      }

      this.server = this.createServer();
      this.sessionHandler = new SessionHandler();
      this.sessionHandler.setMaxInactiveInterval(this.conf.get("http.session.max.inactive.interval", 86400));
      ContextHandlerCollection appHandlers = new ContextHandlerCollection();
      Set contextPaths = new LinkedHashSet();
      Iterator var3 = this.webAppProviders.iterator();

      while(var3.hasNext()) {
         WebAppProvider appProvider = (WebAppProvider)var3.next();
         Configuration appConf = appProvider.getAppConfiguration();
         ServletContextHandler appHandler = appProvider.get();
         String contextPath = appHandler.getContextPath();
         if (contextPath.equals("/")) {
            throw new RuntimeException("Webapps cannot be registered at the root context");
         }

         if (contextPaths.contains(contextPath)) {
            throw new RuntimeException(Utils.format("Webapp already registered at '{}' context", new Object[]{contextPath}));
         }

         appHandler.setSessionHandler(new SessionHandler());
         appHandler.setSecurityHandler(this.createSecurityHandler(this.server, appConf, appHandler, contextPath));
         contextPaths.add(contextPath);
         InstrumentedHandler instrumentedAppHandler = new InstrumentedHandler(this.getRuntimeInfo().getMetrics(), appHandler.getClass().getPackage().getName() + appHandler.getContextPath().replace('/', '.'));
         instrumentedAppHandler.setHandler(appHandler);
         instrumentedAppHandler.setServer(this.server);
         appHandlers.addHandler(instrumentedAppHandler);
      }

      ServletContextHandler appHandler = this.configureRootContext(this.sessionHandler);
      appHandler.setSecurityHandler(this.createSecurityHandler(this.server, this.conf, appHandler, "/"));
      Handler handler = this.configureRedirectionRules(appHandler);
      InstrumentedHandler instrumentedHandler = new InstrumentedHandler(this.getRuntimeInfo().getMetrics(), String.format("%s.%s.%s", handler.getClass().getPackage().getName(), this.serverName, "root"));
      instrumentedHandler.setHandler(handler);
      instrumentedHandler.setServer(this.server);
      appHandlers.addHandler(instrumentedHandler);
      this.server.setHandler(appHandlers);
      if (this.isRedirectorToSSLEnabled()) {
         this.redirector = this.createRedirectorServer();
      }

      this.addToPostStart(() -> {
         Iterator var1 = this.webAppProviders.iterator();

         while(var1.hasNext()) {
            WebAppProvider appProvider = (WebAppProvider)var1.next();
            appProvider.postStart();
         }

      });
   }

   @VisibleForTesting
   Server getServer() {
      return this.server;
   }

   private ServletContextHandler configureRootContext(SessionHandler sessionHandler) {
      ServletContextHandler context = new ServletContextHandler(1);
      context.setSessionHandler(sessionHandler);
      context.setContextPath("/");
      Iterator var3 = this.contextConfigurators.iterator();

      while(var3.hasNext()) {
         ContextConfigurator cc = (ContextConfigurator)var3.next();
         cc.init(context);
      }

      return context;
   }

   private Handler configureRedirectionRules(Handler appHandler) {
      RewriteHandler handler = new RewriteHandler();
      handler.setRewriteRequestURI(false);
      handler.setRewritePathInfo(false);
      handler.setOriginalPathAttribute("requestedPath");
      RewriteRegexRule uiRewriteRule = new RewriteRegexRule();
      uiRewriteRule.setRegex("^/collector/.*");
      uiRewriteRule.setReplacement("/");
      handler.addRule(uiRewriteRule);
      uiRewriteRule = new RewriteRegexRule();
      uiRewriteRule.setRegex("^/sch/.*");
      uiRewriteRule.setReplacement("/");
      handler.addRule(uiRewriteRule);
      uiRewriteRule = new RewriteRegexRule();
      uiRewriteRule.setRegex("^/onBoarding/.*");
      uiRewriteRule.setReplacement("/");
      handler.addRule(uiRewriteRule);
      uiRewriteRule = new RewriteRegexRule();
      uiRewriteRule.setRegex("^/adminApp/.*");
      uiRewriteRule.setReplacement("/");
      handler.addRule(uiRewriteRule);
      handler.setHandler(appHandler);
      HandlerCollection handlerCollection = new HandlerCollection();
      handlerCollection.setHandlers(new Handler[]{handler, appHandler});
      return handlerCollection;
   }

   private List createConstraintMappings() {
      Constraint noAuthConstraint = new Constraint();
      noAuthConstraint.setName("auth");
      noAuthConstraint.setAuthenticate(false);
      noAuthConstraint.setRoles(new String[]{"user"});
      ConstraintMapping noAuthMapping = new ConstraintMapping();
      noAuthMapping.setPathSpec("/*");
      noAuthMapping.setConstraint(noAuthConstraint);
      Constraint publicRestConstraint = new Constraint();
      publicRestConstraint.setName("auth");
      publicRestConstraint.setAuthenticate(false);
      publicRestConstraint.setRoles(new String[]{"user"});
      ConstraintMapping publicRestMapping = new ConstraintMapping();
      publicRestMapping.setPathSpec("/public-rest/*");
      publicRestMapping.setConstraint(publicRestConstraint);
      Constraint restConstraint = new Constraint();
      restConstraint.setName("auth");
      restConstraint.setAuthenticate(true);
      restConstraint.setRoles(new String[]{"user"});
      ConstraintMapping restMapping = new ConstraintMapping();
      restMapping.setPathSpec("/rest/*");
      restMapping.setConstraint(restConstraint);
      Constraint logoutConstraint = new Constraint();
      logoutConstraint.setName("auth");
      logoutConstraint.setAuthenticate(true);
      logoutConstraint.setRoles(new String[]{"user"});
      ConstraintMapping logoutMapping = new ConstraintMapping();
      logoutMapping.setPathSpec("/logout");
      logoutMapping.setConstraint(logoutConstraint);
      Constraint indexConstraint = new Constraint();
      indexConstraint.setName("auth");
      indexConstraint.setAuthenticate(true);
      indexConstraint.setRoles(new String[]{"user"});
      ConstraintMapping indexMapping = new ConstraintMapping();
      indexMapping.setPathSpec("");
      indexMapping.setConstraint(indexConstraint);
      ConstraintMapping docMapping = new ConstraintMapping();
      docMapping.setPathSpec("/docs/*");
      docMapping.setConstraint(indexConstraint);
      Constraint disableTraceConstraint = new Constraint();
      disableTraceConstraint.setName("Disable TRACE");
      disableTraceConstraint.setAuthenticate(true);
      ConstraintMapping disableTraceMapping = new ConstraintMapping();
      disableTraceMapping.setPathSpec("/*");
      disableTraceMapping.setMethod("TRACE");
      disableTraceMapping.setConstraint(disableTraceConstraint);
      return ImmutableList.of(disableTraceMapping, restMapping, indexMapping, docMapping, logoutMapping, noAuthMapping, publicRestMapping);
   }

   protected SecurityHandler createSecurityHandler(Server server, Configuration appConf, ServletContextHandler appHandler, String appContext) {
      String auth = this.conf.get("http.authentication", "none");
      boolean isDPMEnabled = this.runtimeInfo.isDPMEnabled();
      ConstraintSecurityHandler securityHandler;
      if (isDPMEnabled && !this.runtimeInfo.isRemoteSsoDisabled()) {
         securityHandler = this.configureSSO(appConf, appHandler, appContext);
      } else {
         switch (auth) {
            case "none":
               securityHandler = null;
               break;
            case "digest":
            case "basic":
               securityHandler = this.configureDigestBasic(appConf, server, auth);
               break;
            case "form":
               securityHandler = this.configureForm(appConf, server, auth);
               break;
            default:
               throw new RuntimeException(Utils.format("Invalid authentication mode '{}', must be one of '{}'", new Object[]{auth, AUTHENTICATION_MODES}));
         }
      }

      if (securityHandler != null) {
         List constraintMappings = new ArrayList();
         constraintMappings.addAll(this.createConstraintMappings());
         securityHandler.setConstraintMappings(constraintMappings);
      }

      return securityHandler;
   }

   private void validateRealmFile(File realmFile) {
      boolean checkRealmFilePermission = this.conf.get("http.realm.file.permission.check", true);
      if (checkRealmFilePermission) {
         if (!realmFile.exists()) {
            throw new RuntimeException(Utils.format("Realm file '{}' does not exists", new Object[]{realmFile}));
         } else if (!realmFile.isFile()) {
            throw new RuntimeException(Utils.format("Realm file '{}' is not a file", new Object[]{realmFile}));
         } else {
            try {
               Set permissions = Files.getPosixFilePermissions(realmFile.toPath());
               permissions.removeAll(OWNER_PERMISSIONS);
               if (!permissions.isEmpty()) {
                  throw new RuntimeException(Utils.format("The permissions of the realm file '{}' should be owner only", new Object[]{realmFile}));
               }
            } catch (IOException var4) {
               throw new RuntimeException(Utils.format("Could not get the permissions of the realm file '{}', {}", new Object[]{realmFile, var4.toString()}), var4);
            }
         }
      }
   }

   public void processRegistrationResponse(RegistrationResponseJson response) {
      LOG.info("Received registration command from Control Hub");

      try {
         if (!response.getConfiguration().isEmpty()) {
            RuntimeInfo.storeControlHubConfigs(this.runtimeInfo, response.getConfiguration());
            this.conf.set(response.getConfiguration());
            String dpmMaskConfiguration = (String)response.getConfiguration().get("pii.masking.strict");
            PIIMasker.setIsStrict(Boolean.parseBoolean(dpmMaskConfiguration));
         }
      } catch (IOException var3) {
         throw new RuntimeException(var3.toString(), var3);
      }

      if (response.getDpmAttributes() != null) {
         RuntimeInfo.storeControlHubAttributes(this.runtimeInfo, response.getDpmAttributes());
      }

   }

   protected RemoteSSOService createRemoteSSOService(Configuration appConf) {
      RemoteSSOService remoteSsoService = new RemoteSSOService();
      remoteSsoService.setConfiguration(appConf);
      remoteSsoService.setRegistrationResponseDelegate(this);
      this.getRuntimeInfo().setAttribute(DpmClientInfo.RUNTIME_INFO_ATTRIBUTE_KEY, remoteSsoService.getDpmClientInfo());
      return remoteSsoService;
   }

   protected boolean isDisconnectedSSOModeEnabled() {
      return false;
   }

   private ConstraintSecurityHandler configureSSO(Configuration appConf, ServletContextHandler appHandler, String appContext) {
      String componentId = this.getComponentId(appConf);
      String appToken = this.getAppAuthToken(appConf);
      Utils.checkArgument(appToken != null && !appToken.trim().isEmpty(), Utils.format("{} cannot be NULL or empty in '{}' component. ", new Object[]{"dpm.appAuthToken", componentId}));
      LOG.debug("Initializing DPM componentId '{}'", componentId);
      ConstraintSecurityHandler security = new ConstraintSecurityHandler();
      RemoteSSOService remoteSsoService = this.createRemoteSSOService(appConf);
      remoteSsoService.setComponentId(componentId);
      remoteSsoService.setApplicationAuthToken(appToken);
      LOG.info("DPM component ID '{}' application authentication token '{}'", componentId, SSOUtils.tokenForLog(appToken));
      SSOService ssoService;
      if (this.isDisconnectedSSOModeEnabled()) {
         LOG.info("Support for DPM disconnected mode is enabled");
         DisconnectedSSOManager disconnectedSSOManager = new DisconnectedSSOManager(this.getRuntimeInfo().getDataDir(), appConf);
         disconnectedSSOManager.setEnabled(true);
         disconnectedSSOManager.registerResources(appHandler);
         DisconnectedSSOService disconnectedSSOService = disconnectedSSOManager.getSsoService();
         ssoService = new FailoverSSOService(remoteSsoService, disconnectedSSOService);
      } else {
         LOG.debug("Support for DPM disconnected mode is disabled");
         ssoService = remoteSsoService;
      }

      this.addToPostStart(() -> {
         LOG.debug("Validating application token for DPM component ID '{}'", componentId);
         ssoService.register(this.getRegistrationAttributes());
         this.runtimeInfo.setRemoteRegistrationStatus(true);
      });
      SSOService proxySsoService = new ProxySSOService((SSOService)ssoService);
      ((List)this.getRuntimeInfo().getAttribute("ssoServices")).add(proxySsoService);
      appHandler.getServletContext().setAttribute("ssoService", proxySsoService);
      security.setAuthenticator(this.injectActivationCheck(new SSOAuthenticator(appContext, proxySsoService, appConf, this.runtimeInfo.getProductName())));
      return security;
   }

   protected Authenticator injectActivationCheck(Authenticator authenticator) {
      return (Authenticator)(this.activation == null ? authenticator : new ActivationAuthenticator(authenticator, this.activation));
   }

   private ConstraintSecurityHandler configureDigestBasic(Configuration conf, Server server, String mode) {
      LoginService loginService = this.getLoginService(conf, mode);
      server.addBean(loginService);
      ConstraintSecurityHandler security = new ConstraintSecurityHandler();
      switch (mode) {
         case "digest":
            security.setAuthenticator(this.injectActivationCheck(new ProxyAuthenticator(new DigestAuthenticator(), this.runtimeInfo, conf)));
            break;
         case "basic":
            security.setAuthenticator(this.injectActivationCheck(new ProxyAuthenticator(new BasicAuthenticator(), this.runtimeInfo, conf)));
      }

      security.setLoginService(loginService);
      return security;
   }

   @VisibleForTesting
   ConstraintSecurityHandler configureForm(Configuration conf, Server server, String mode) {
      ConstraintSecurityHandler securityHandler = new ConstraintSecurityHandler();
      LoginService loginService = this.getLoginService(conf, mode);
      server.addBean(loginService);
      securityHandler.setLoginService(loginService);
      FormAuthenticator authenticator = new FormAuthenticator("/login.html", "/login.html?error=true", true);
      securityHandler.setAuthenticator(this.injectActivationCheck(new ProxyAuthenticator(authenticator, this.runtimeInfo, conf)));
      return securityHandler;
   }

   private boolean isSSLEnabled() {
      return this.conf.get("https.port", -1) != -1;
   }

   private void checkValidPorts() {
      if (this.conf.get("http.port", 0) == 0 && this.conf.get("https.port", -1) != -1 || this.conf.get("https.port", -1) == 0 && this.conf.get("http.port", 0) != -1) {
         throw new IllegalArgumentException("Invalid port combination for http and https, If http port is set to 0 (random), then https should be set to -1 or vice versa");
      }
   }

   private boolean isRedirectorToSSLEnabled() {
      return this.conf.get("https.port", -1) != -1 && this.conf.get("http.port", 0) != -1;
   }

   private Server createServer() {
      this.port = this.isSSLEnabled() ? this.conf.get("https.port", -1) : this.conf.get("http.port", 0);
      String hostname = this.conf.get("http.bindHost", "0.0.0.0");
      QueuedThreadPool qtp = new InstrumentedQueuedThreadPool(this.getRuntimeInfo().getMetrics(), this.conf.get("http.maxThreads", 200));
      qtp.setName(this.serverName);
      qtp.setDaemon(true);
      Server server = new LimitedMethodServer(qtp);
      this.httpConf = this.configureForwardRequestCustomizer(this.httpConf);
      this.httpConf = this.configureRewriteCompactPath(this.httpConf);
      if (!this.isSSLEnabled()) {
         InetSocketAddress addr = new InetSocketAddress(hostname, this.port);
         ServerConnector connector = new ServerConnector(server, new ConnectionFactory[]{new HttpConnectionFactory(this.httpConf)});
         connector.setHost(addr.getHostName());
         connector.setPort(addr.getPort());
         server.setConnectors(new Connector[]{connector});
      } else {
         HttpConfiguration httpsConf = new HttpConfiguration(this.httpConf);
         httpsConf.addCustomizer(new SecureRequestCustomizer());
         SslContextFactory.Server sslContextFactory = this.createSslContextFactory();
         SslConnectionFactory ssl;
         ServerConnector httpsConnector;
         if (this.conf.get("http2.enable", false)) {
            HTTP2ServerConnectionFactory h2 = new HTTP2ServerConnectionFactory(httpsConf);
            ALPNServerConnectionFactory alpn = new ALPNServerConnectionFactory(new String[0]);
            alpn.setDefaultProtocol("h2");
            ssl = new SslConnectionFactory(sslContextFactory, alpn.getProtocol());
            httpsConnector = new ServerConnector(server, new ConnectionFactory[]{ssl, alpn, h2, new HttpConnectionFactory(httpsConf)});
         } else {
            ssl = new SslConnectionFactory(sslContextFactory, HttpVersion.HTTP_1_1.asString());
            httpsConnector = new ServerConnector(server, new ConnectionFactory[]{ssl, new HttpConnectionFactory(httpsConf)});
         }

         httpsConnector.setPort(this.port);
         httpsConnector.setHost(hostname);
         server.setConnectors(new Connector[]{httpsConnector});
      }

      return server;
   }

   protected SslContextFactory.Server createSslContextFactory() {
      SslContextFactory.Server sslContextFactory = new SslContextFactory.Server();
      File keyStore = getHttpsKeystore(this.conf, this.runtimeInfo.getConfigDir(), this.runtimeInfo.getResourcesDir());
      if (!keyStore.exists()) {
         throw new RuntimeException(Utils.format("KeyStore file '{}' does not exist", new Object[]{keyStore.getPath()}));
      } else {
         String password = this.conf.get("https.keystore.password", "${file(\"keystore-password.txt\")}").trim();
         sslContextFactory.setKeyStorePath(keyStore.getPath());
         sslContextFactory.setKeyStorePassword(password);
         sslContextFactory.setKeyManagerPassword(password);
         if (this.conf.get("http2.enable", false)) {
            sslContextFactory.setProvider("Conscrypt");
            sslContextFactory.setCipherComparator(HTTP2Cipher.COMPARATOR);
            sslContextFactory.setUseCipherSuitesOrder(true);
         }

         File trustStoreFile = getHttpsTruststore(this.conf, this.runtimeInfo.getConfigDir(), this.runtimeInfo.getResourcesDir());
         if (trustStoreFile != null) {
            if (!trustStoreFile.exists()) {
               throw new IllegalStateException(Utils.format("Truststore file: '{}' doesn't exist", new Object[]{trustStoreFile.getAbsolutePath()}));
            }

            sslContextFactory.setTrustStorePath(trustStoreFile.getPath());
            String trustStorePassword = (String)Utils.checkNotNull(this.conf.get("https.truststore.password", HTTPS_TRUSTSTORE_PASSWORD_DEFAULT), "https.truststore.password");
            sslContextFactory.setTrustStorePassword(trustStorePassword.trim());
         }

         return sslContextFactory;
      }
   }

   private void setSSLContext() {
      Connector[] var1 = this.server.getConnectors();
      int var2 = var1.length;

      for(int var3 = 0; var3 < var2; ++var3) {
         Connector connector = var1[var3];
         Iterator var5 = connector.getConnectionFactories().iterator();

         while(var5.hasNext()) {
            ConnectionFactory connectionFactory = (ConnectionFactory)var5.next();
            if (connectionFactory instanceof SslConnectionFactory) {
               this.runtimeInfo.setSSLContext(((SslConnectionFactory)connectionFactory).getSslContextFactory().getSslContext());
            }
         }
      }

      if (this.runtimeInfo.getSSLContext() == null) {
         throw new IllegalStateException("Unexpected error, SSLContext is not set for https enabled server");
      }
   }

   static File getHttpsTruststore(Configuration conf, String configDir, String resourcesDir) {
      String httpsTruststorePath = conf.get("https.truststore.path", HTTPS_TRUSTSTORE_PATH_DEFAULT);
      if (httpsTruststorePath != null && !httpsTruststorePath.trim().isEmpty()) {
         if (Paths.get(httpsTruststorePath).isAbsolute()) {
            return (new File(httpsTruststorePath)).getAbsoluteFile();
         } else {
            File configDirFile = new File(configDir, httpsTruststorePath);
            return configDirFile.exists() ? configDirFile.getAbsoluteFile() : (new File(resourcesDir, httpsTruststorePath)).getAbsoluteFile();
         }
      } else {
         LOG.info(Utils.format("TrustStore config '{}' is not set, will pickup truststore from $JAVA_HOME/jre/lib/security/cacerts", new Object[]{"https.truststore.path"}));
         return null;
      }
   }

   @VisibleForTesting
   static File getHttpsKeystore(Configuration conf, String configDir, String resourcesDir) {
      String httpsKeystorePath = conf.get("https.keystore.path", "keystore.jks");
      if (Paths.get(httpsKeystorePath).isAbsolute()) {
         return (new File(httpsKeystorePath)).getAbsoluteFile();
      } else {
         File configDirFile = new File(configDir, httpsKeystorePath);
         return configDirFile.exists() ? configDirFile.getAbsoluteFile() : (new File(resourcesDir, httpsKeystorePath)).getAbsoluteFile();
      }
   }

   private Server createRedirectorServer() {
      int unsecurePort = this.conf.get("http.port", 0);
      String hostname = this.conf.get("http.bindHost", "0.0.0.0");
      QueuedThreadPool qtp = new QueuedThreadPool(25);
      qtp.setName(this.serverName + "Redirector");
      qtp.setDaemon(true);
      Server server = new LimitedMethodServer(qtp);
      InetSocketAddress addr = new InetSocketAddress(hostname, unsecurePort);
      ServerConnector connector = new ServerConnector(server);
      connector.setHost(addr.getHostName());
      connector.setPort(addr.getPort());
      server.setConnectors(new Connector[]{connector});
      ServletContextHandler context = new ServletContextHandler();
      context.addServlet(new ServletHolder(new RedirectorServlet()), "/*");
      context.setContextPath("/");
      server.setHandler(context);
      return server;
   }

   void addToPostStart(Runnable runnable) {
      this.postStartRunnables.add(runnable);
   }

   void postStart() {
      Iterator var1 = this.postStartRunnables.iterator();

      while(var1.hasNext()) {
         Runnable runnable = (Runnable)var1.next();
         runnable.run();
      }

   }

   protected String getHttpUrl(boolean removeTrailingSlashes) {
      return this.runtimeInfo.getBaseHttpUrl(removeTrailingSlashes);
   }

   protected void runTask() {
      if (!this.runtimeInfo.isEmbedded()) {
         this.runTaskInternal();

         try {
            WebServerAgentCondition.waitForCredentials();
         } catch (InterruptedException var2) {
            LOG.error("Interrupted while waiting for credentials to be deployed", var2);
         }

      }
   }

   private void runTaskInternal() {
      Iterator var1 = this.contextConfigurators.iterator();
      while(var1.hasNext()) {
         ContextConfigurator cc = (ContextConfigurator)var1.next();
         cc.start();
      }

      try {
         this.server.start();
         this.port = this.server.getURI().getPort();
         this.sessionHandler.setSessionCookie("JSESSIONID_" + this.port);

         String baseHttpUrl = "http://";
         try {
            if (this.isSSLEnabled()) {
               baseHttpUrl = "https://";
            }
            String hostname = conf.get(HTTP_BIND_HOST, HTTP_BIND_HOST_DEFAULT);
            baseHttpUrl += !"0.0.0.0".equals(hostname) ? hostname : InetAddress.getLocalHost().getCanonicalHostName();
            baseHttpUrl = baseHttpUrl + ":" + this.port;
            if (this.runtimeInfo.getBaseHttpUrl(true).equals("UNDEF")) {
               this.runtimeInfo.setBaseHttpUrl(baseHttpUrl);
            }

            this.runtimeInfo.setOriginalHttpUrl(baseHttpUrl);
         } catch (UnknownHostException var6) {
            LOG.debug("Exception during hostname resolution: {0}", var6);
            baseHttpUrl = this.server.getURI().toString();
            if (this.runtimeInfo.getBaseHttpUrl(true).equals("UNDEF")) {
               this.runtimeInfo.setBaseHttpUrl(baseHttpUrl);
            }

            this.runtimeInfo.setOriginalHttpUrl(baseHttpUrl);
         }

         System.out.println(Utils.format("Running on URI : '{}'", new Object[]{this.getHttpUrl(false)}));
         LOG.info("Running on URI : '{}'", this.getHttpUrl(false));
         Connector[] var10 = this.server.getConnectors();
         int var11 = var10.length;

         for(int var3 = 0; var3 < var11; ++var3) {
            Connector connector = var10[var3];
            if (connector instanceof ServerConnector) {
               this.port = ((ServerConnector)connector).getLocalPort();
            }
         }
      } catch (Exception var7) {
         throw new RuntimeException(var7);
      }

      if (this.redirector != null) {
         try {
            this.redirector.start();
            LOG.debug("Running HTTP redirector to HTTPS on port '{}'", this.conf.get("http.port", 0));
         } catch (Exception var5) {
            throw new RuntimeException(var5);
         }
      }

      if (this.isSSLEnabled()) {
         this.setSSLContext();
      }

      this.postStart();
   }

   public URI getServerURI() throws ServerNotYetRunningException {
      if (!this.server.isStarted()) {
         throw new ServerNotYetRunningException("Server has not yet started");
      } else {
         return this.server.getURI();
      }
   }

   protected void stopTask() {
      boolean var14 = false;

      label152: {
         Iterator var1;
         ContextConfigurator cc;
         label153: {
            try {
               var14 = true;
               if (this.server != null) {
                  this.server.stop();
                  var14 = false;
               } else {
                  var14 = false;
               }
               break label153;
            } catch (Exception var19) {
               LOG.error("Error while stopping Jetty, {}", var19.toString(), var19);
               var14 = false;
            } finally {
               if (var14) {
                  Iterator var5 = this.contextConfigurators.iterator();

                  while(var5.hasNext()) {
                     cc = (ContextConfigurator)var5.next();

                     try {
                        cc.stop();
                     } catch (Exception var15) {
                        LOG.error("Error while stopping '{}', {}", new Object[]{cc.getClass().getSimpleName(), var15.toString(), var15});
                     }
                  }

               }
            }

            var1 = this.contextConfigurators.iterator();

            while(true) {
               if (!var1.hasNext()) {
                  break label152;
               }

               cc = (ContextConfigurator)var1.next();

               try {
                  cc.stop();
               } catch (Exception var17) {
                  LOG.error("Error while stopping '{}', {}", new Object[]{cc.getClass().getSimpleName(), var17.toString(), var17});
               }
            }
         }

         var1 = this.contextConfigurators.iterator();

         while(var1.hasNext()) {
            cc = (ContextConfigurator)var1.next();

            try {
               cc.stop();
            } catch (Exception var18) {
               LOG.error("Error while stopping '{}', {}", new Object[]{cc.getClass().getSimpleName(), var18.toString(), var18});
            }
         }
      }

      if (this.redirector != null) {
         try {
            this.redirector.stop();
         } catch (Exception var16) {
            LOG.error("Error while stopping redirector Jetty, {}", var16.toString(), var16);
         }
      }

   }

   protected LoginService getLoginService(Configuration conf, String mode) {
      LoginService loginService = null;
      String loginModule = this.conf.get(HTTP_AUTHENTICATION_LOGIN_MODULE, HTTP_AUTHENTICATION_LOGIN_MODULE_DEFAULT);
      switch (loginModule) {
         case FILE:
            String realm = conf.get("http.digest.realm", mode + "-realm");
            File realmFile = (new File(this.runtimeInfo.getConfigDir(), realm + ".properties")).getAbsoluteFile();
            this.validateRealmFile(realmFile);
            loginService = new SdcHashLoginService(realm, realmFile.getAbsolutePath());
            break;
         case LDAP:
            String ldapConfigFileName = System.getProperty("java.security.auth.login.config", null);
            if (null == ldapConfigFileName) {
               File ldapConfigFile = (new File(this.runtimeInfo.getConfigDir(), "ldap-login.conf")).getAbsoluteFile();
               System.setProperty("java.security.auth.login.config", ldapConfigFile.getAbsolutePath());
            }

            this.roleMapping = this.parseRoleMapping(conf.get("http.authentication.ldap.role.mapping", ""));
            String loginModuleName = conf.get("ldap.login.module.name", "ldap");
            if (loginModuleName.trim().isEmpty()) {
               loginModuleName = "ldap";
            }

            javax.security.auth.login.Configuration.getConfiguration();
            javax.security.auth.login.Configuration.setConfiguration((javax.security.auth.login.Configuration)null);
            if ("digest".equals(mode)) {
               AppConfigurationEntry[] configEntries = javax.security.auth.login.Configuration.getConfiguration().getAppConfigurationEntry(loginModuleName);
               if (configEntries.length == 1) {
                  String forceBindingLogin = (String)configEntries[0].getOptions().get("forceBindingLogin");
                  if (forceBindingLogin != null && Boolean.parseBoolean(forceBindingLogin.trim())) {
                     throw new RuntimeException("Digest authentication cannot be used with LDAP 'forceBindingLoging' set to true");
                  }
               }
            }

            loginService = new JAASLoginService(loginModuleName);
            ((LoginService)loginService).setIdentityService(new DefaultIdentityService() {
               public UserIdentity newUserIdentity(Subject subject, Principal userPrincipal, String[] roles) {
                  Set rolesSet = new HashSet();
                  rolesSet.add("user");
                  String[] var5 = roles;
                  int var6 = roles.length;

                  for(int var7 = 0; var7 < var6; ++var7) {
                     String role = var5[var7];
                     Set dcRoles = WebServerTask.this.tryMappingRole(role);
                     if (dcRoles != null && dcRoles.size() > 0) {
                        rolesSet.addAll(dcRoles);
                     } else {
                        rolesSet.add(role);
                     }
                  }

                  return new DefaultUserIdentity(subject, userPrincipal, (String[])rolesSet.toArray(new String[rolesSet.size()]));
               }
            });
            break;
         default:
            throw new RuntimeException(Utils.format("Invalid Authentication Login Module '{}', must be one of '{}'", new Object[]{loginModule, LOGIN_MODULES}));
      }

      return (LoginService)loginService;
   }

   private Map parseRoleMapping(String option) {
      if (option != null && option.trim().length() != 0) {
         Map roleMapping = new HashMap();

         try {
            String[] mappings = option.split(";");
            String[] var4 = mappings;
            int var5 = mappings.length;

            for(int var6 = 0; var6 < var5; ++var6) {
               String mapping = var4[var6];
               String[] map = mapping.split(":", 2);
               String ldapRole = map[0].trim();
               String[] streamSetsRoles = map[1].split(",");
               roleMapping.computeIfAbsent(ldapRole, (k) -> {
                  return new HashSet();
               });
               Set streamSetsRolesSet = (Set)roleMapping.get(ldapRole);
               String[] var12 = streamSetsRoles;
               int var13 = streamSetsRoles.length;

               for(int var14 = 0; var14 < var13; ++var14) {
                  String streamSetsRole = var12[var14];
                  streamSetsRolesSet.add(streamSetsRole.trim());
               }
            }

            return roleMapping;
         } catch (Exception var16) {
            throw new RuntimeException(Utils.format("Invalid LDAP group to Data Collector role mapping configuration - '{}'.", new Object[]{option, var16.getMessage()}), var16);
         }
      } else {
         throw new RuntimeException(Utils.format("LDAP group to Data Collector role mapping configuration - '{}' is empty", new Object[]{"http.authentication.ldap.role.mapping"}));
      }
   }

   protected Set tryMappingRole(String role) {
      Set roles = new HashSet();
      if (this.roleMapping != null && !this.roleMapping.isEmpty()) {
         Set streamSetsRoles = (Set)this.roleMapping.get(role);
         if (streamSetsRoles != null) {
            Iterator var4 = streamSetsRoles.iterator();

            while(var4.hasNext()) {
               String streamSetsRole = (String)var4.next();
               roles.add(streamSetsRole);
            }
         }

         return roles;
      } else {
         return roles;
      }
   }

   protected abstract String getAppAuthToken(Configuration var1);

   protected abstract String getComponentId(Configuration var1);

   protected Map getRegistrationAttributes() {
      return ImmutableMap.of("baseHttpUrl", this.runtimeInfo.getBaseHttpUrl(true));
   }

   @VisibleForTesting
   HttpConfiguration configureForwardRequestCustomizer(HttpConfiguration httpConf) {
      if (this.conf.get("http.enable.forwarded.requests", false)) {
         httpConf.addCustomizer(new ForwardedRequestCustomizer());
      }

      return httpConf;
   }

   private HttpConfiguration configureRewriteCompactPath(HttpConfiguration httpConf) {
      if (this.conf.get("http.enable.rewrite.compact.path", false)) {
         RewriteCustomizer rewrite = new RewriteCustomizer();
         rewrite.addRule(new CompactPathRule());
         httpConf.addCustomizer(rewrite);
      }

      return httpConf;
   }

   @VisibleForTesting
   HttpConfiguration getHttpConf() {
      return this.httpConf;
   }

   static {
      OWNER_PERMISSIONS = ImmutableSet.of(PosixFilePermission.OWNER_EXECUTE, PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE);
   }

   private class RedirectorServlet extends HttpServlet {
      private RedirectorServlet() {
      }

      protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
         StringBuffer sb = req.getRequestURL();
         String qs = req.getQueryString();
         if (qs != null) {
            sb.append("?").append(qs);
         }

         URL httpUrl = new URL(sb.toString());
         URL httpsUrl = new URL("https", httpUrl.getHost(), WebServerTask.this.port, httpUrl.getFile());
         resp.sendRedirect(httpsUrl.toString());
      }

      // $FF: synthetic method
      RedirectorServlet(Object x1) {
         this();
      }
   }
}
