package com.streamsets.datacollector.main;

import com.codahale.metrics.MetricRegistry;
import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.util.AuthzRole;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.system.OperatingSystem;
import com.streamsets.datacollector.util.system.OperatingSystemManager;
import com.streamsets.datacollector.util.system.SystemUtils;
import com.streamsets.pipeline.api.gateway.GatewayInfo;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.file.FileStore;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.Security;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.net.ssl.SSLContext;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class RuntimeInfo {
   private static final Logger LOG = LoggerFactory.getLogger(RuntimeInfo.class);
   public static final String SPLITTER = "|";
   public static final String CONFIG_DIR = ".conf.dir";
   public static final String DATA_DIR = ".data.dir";
   public static final String SAMPLE_PIPELINES_DATA_DIR = ".sample-pipelines.dir";
   public static final String LOG_DIR = ".log.dir";
   public static final String RESOURCES_DIR = ".resources.dir";
   public static final String USER_LIBS_DIR = ".userLibs.dir";
   public static final String EXTERNAL_RESOURCES_DIR = ".externalResources.dir";
   public static final String LIBEXEC_DIR = ".libexec.dir";
   public static final String STATIC_WEB_DIR = ".static-web.dir";
   public static final String TRANSIENT_ENVIRONMENT_SUFFIX = ".transient-env";
   public static final String UNDEF = "UNDEF";
   public static final String CALLBACK_URL = "/public-rest/v1/cluster/callbackWithResponse";
   public static final String SCH_CONF_OVERRIDE = "control-hub-pushed.properties";
   public static final String SDC_PRODUCT = "sdc";
   public static final String SECURITY_PREFIX = "java.security.";
   public static final String PIPELINE_ACCESS_CONTROL_ENABLED = "pipeline.access.control.enabled";
   public static final boolean PIPELINE_ACCESS_CONTROL_ENABLED_DEFAULT = false;
   public static final String DPM_COMPONENT_TYPE_CONFIG = "dpm.componentType";
   public static final String DC_COMPONENT_TYPE = "dc";
   public static final String STREAMFLAKE_COMPONENT_TYPE = "streamflake";
   public static final String SNOWPARK_COMPONENT_TYPE = "snowpark";
   public static final String PIPELINE_ENABLE_SNOWFLAKE_CONNECTION = "pipeline.config.snowflake.connection";
   public static final String EMBEDDED_FLAG = "EMBEDDED";
   public static final String DPM_ATTRIBUTE_IS_STATIC_WEB_DISABLED = "DPM_ATTRIBUTE_STATIC_WEB_DISABLED";
   public static final String DPM_ATTRIBUTE_IS_TELEMETRY_DEFAULT_OPT_IN = "DPM_ATTRIBUTE_IS_TELEMETRY_DEFAULT_OPT_IN";
   public static final String HTTP_NON_PROXY_HOSTS = "http.nonProxyHosts";
   public static final String HTTP_BIND_HOST = "http.bindHost";
   private static final String HTTP_BIND_HOST_DEFAULT = "0.0.0.0";
   private boolean DPMEnabled;
   private boolean aclEnabled;
   private boolean remoteSsoDisabled;
   private String deploymentId;
   private String componentType = "dc";
   private static final String USER_ROLE = "user";
   public static final String LOG4J_CONFIGURATION_URL_ATTR = "log4j2.configuration.url";
   public static final String LOG4J_PROPERTIES = "-log4j2.properties";
   private static final String STREAMSETS_LIBRARIES_EXTRA_DIR_SYS_PROP = "STREAMSETS_LIBRARIES_EXTRA_DIR";
   private static final String SDC_EXTERNAL_RESOURCES_SYS_PROP = "SDC_EXTERNAL_RESOURCES";
   protected static final String BASE_HTTP_URL_ATTR = "%s.base.http.url";
   private static final String GATEWAY_END_POINT_TEMPLATE = "{}/{}/v1/gateway/{}";
   private static final int CHECK_FILE_SIZE = 1048576;
   public static final int EXIT_CODE_OK = 0;
   public static final int EXIT_CODE_RESTART = 88;
   private final MetricRegistry metrics;
   private List stageLibraryClassLoaders;
   private String httpUrl;
   private String originalHttpUrl;
   private String appAuthToken;
   private final Map<String, Object> attributes;
   private ShutdownHandler shutdownRunnable;
   private final Map authenticationTokens;
   protected final String productName;
   protected final String propertyPrefix;
   private final UUID randomUUID;
   private SSLContext sslContext;
   private boolean remoteRegistrationSuccessful;
   private final Map apiGatewayInfoMap = new HashMap();
   private boolean staticWebDisabled = false;
   private static final OperatingSystem operatingSystem = (new OperatingSystemManager()).getOS();
   private static final int javaVersion = SystemUtils.getJavaVersionNumber();
   private static final String timeZone = SystemUtils.getTimeZone();
   private static final String timeOffset = SystemUtils.getTimeOffset();

   public RuntimeInfo(String productName, String propertyPrefix, MetricRegistry metrics, List stageLibraryClassLoaders) {
      this.metrics = metrics;
      if (stageLibraryClassLoaders != null) {
         this.stageLibraryClassLoaders = ImmutableList.copyOf(stageLibraryClassLoaders);
      } else {
         this.stageLibraryClassLoaders = null;
      }

      this.productName = productName;
      this.propertyPrefix = propertyPrefix;
      this.httpUrl = "UNDEF";
      this.attributes = new ConcurrentHashMap();
      this.authenticationTokens = new HashMap();
      this.reloadAuthenticationToken();
      this.randomUUID = UUID.randomUUID();
      checkOutputDirs(Arrays.asList(this.getRuntimeDir(), this.getDataDir(), this.getLogDir()), 1048576);
   }

   protected UUID getRandomUUID() {
      return this.randomUUID;
   }

   public abstract void init();

   public abstract String getId();

   public abstract String getMasterSDCId();

   public abstract String getRuntimeDir();

   public abstract boolean isClusterSlave();

   public MetricRegistry getMetrics() {
      return this.metrics;
   }

   public void setBaseHttpUrl(String url) {
      this.httpUrl = url;
   }

   public String getBaseHttpUrl(boolean removeTrailingSlashes) {
      return removeTrailingSlashes ? StringUtils.stripEnd(this.httpUrl, "/") : this.httpUrl;
   }

   public void setOriginalHttpUrl(String url) {
      this.originalHttpUrl = url;
   }

   public String getOriginalHttpUrl() {
      return StringUtils.stripEnd(this.originalHttpUrl, "/");
   }

   public String getStaticWebDir() {
      return System.getProperty(this.propertyPrefix + ".static-web.dir", this.getRuntimeDir() + "/" + this.propertyPrefix + "-static-web");
   }

   public String getConfigDir() {
      return System.getProperty(this.propertyPrefix + ".conf.dir", this.getRuntimeDir() + "/etc");
   }

   public String getLogDir() {
      return System.getProperty(this.propertyPrefix + ".log.dir", this.getRuntimeDir() + "/log");
   }

   public String getLog4jPropertiesFileName() {
      return this.propertyPrefix + "-log4j2.properties";
   }

   public String getDataDir() {
      return System.getProperty(this.propertyPrefix + ".data.dir", this.getRuntimeDir() + "/var");
   }

   public String getSamplePipelinesDir() {
      return System.getProperty(this.propertyPrefix + ".sample-pipelines.dir", this.getRuntimeDir() + "/samplePipelines");
   }

   public String getLibexecDir() {
      return System.getProperty(this.propertyPrefix + ".libexec.dir", this.getRuntimeDir() + "/libexec");
   }

   public String getResourcesDir() {
      return System.getProperty(this.propertyPrefix + ".resources.dir", this.getRuntimeDir() + "/externalResources/resources");
   }

   public String getLibsExtraDir() {
      return System.getProperty("STREAMSETS_LIBRARIES_EXTRA_DIR", null);
   }

   public String getUserLibsDir() {
      return System.getProperty(this.propertyPrefix + ".userLibs.dir", null);
   }

   public String getExternalResourcesDir() {
      return System.getProperty(this.propertyPrefix + ".externalResources.dir", this.getRuntimeDir() + "/externalResources");
   }

   public OperatingSystem getOperatingSystem() {
      return operatingSystem;
   }

   public int getJavaVersion() {
      return javaVersion;
   }

   public String getTimeZone() {
      return timeZone;
   }

   public String getTimeOffset() {
      return timeOffset;
   }

   public boolean hasAttribute(String key) {
      Utils.checkNotNull(key, "key");
      return this.attributes.containsKey(key);
   }

   public void setAttribute(String key, Object value) {
      Utils.checkNotNull(key, "key");
      this.attributes.put(key, value);
   }

   public void removeAttribute(String key) {
      Utils.checkNotNull(key, "key");
      this.attributes.remove(key);
   }

   public Object getAttribute(String key) {
      Utils.checkNotNull(key, "key");
      return this.attributes.get(key);
   }

   public List getStageLibraryClassLoaders() {
      return this.stageLibraryClassLoaders;
   }

   public void log(Logger log) {
      log.info("Runtime info:");
      log.info("  Java version  : {}", System.getProperty("java.runtime.version"));
      log.info("  SDC ID        : {}", this.getId());
      log.info("  Runtime dir   : {} {}", this.getRuntimeDir(), this.sizeOfDir(this.getRuntimeDir()));
      log.info("  Config dir    : {} {}", this.getConfigDir(), this.sizeOfDir(this.getConfigDir()));
      log.info("  Data dir      : {} {}", this.getDataDir(), this.sizeOfDir(this.getDataDir()));
      log.info("  Log dir       : {} {}", this.getLogDir(), this.sizeOfDir(this.getLogDir()));
      log.info("  Extra Libs dir: {} {}", this.getLibsExtraDir(), this.sizeOfDir(this.getLibsExtraDir()));
   }

   private String sizeOfDir(String directory) {
      try {
         Path path = Paths.get(directory);
         FileStore store = Files.getFileStore(path.getRoot());
         return Utils.format("(total {}, unallocated {}, root {})", new Object[]{FileUtils.byteCountToDisplaySize(store.getTotalSpace()), FileUtils.byteCountToDisplaySize(store.getUnallocatedSpace()), path.getRoot()});
      } catch (Exception var4) {
         return "";
      }
   }

   public void setShutdownHandler(ShutdownHandler runnable) {
      this.shutdownRunnable = runnable;
   }

   public void shutdown(int status) {
      if (this.shutdownRunnable != null) {
         this.shutdownRunnable.setExistStatus(status);
         this.shutdownRunnable.run();
      }

   }

   public Map getAuthenticationTokens() {
      return this.authenticationTokens;
   }

   public boolean isValidAuthenticationToken(String authToken) {
      String[] authTokens = authToken.split(",");
      String[] var3 = authTokens;
      int var4 = authTokens.length;

      for(int var5 = 0; var5 < var4; ++var5) {
         String token = var3[var5];
         String[] strArr = token.split("\\|");
         if (strArr.length <= 1) {
            return false;
         }

         String role = strArr[1];
         String tokenCache = (String)this.authenticationTokens.get(role);
         if (!token.equals(tokenCache)) {
            return false;
         }
      }

      return true;
   }

   public String[] getRolesFromAuthenticationToken(String authToken) {
      List roles = new ArrayList();
      roles.add("user");
      String[] authTokens = authToken.split(",");
      String[] var4 = authTokens;
      int var5 = authTokens.length;

      for(int var6 = 0; var6 < var5; ++var6) {
         String token = var4[var6];
         String[] strArr = token.split("\\|");
         if (strArr.length > 1) {
            roles.add(strArr[1]);
         }
      }

      return (String[])roles.toArray(new String[roles.size()]);
   }

   public void reloadAuthenticationToken() {
      String[] var1 = AuthzRole.ALL_ROLES;
      int var2 = var1.length;

      for(int var3 = 0; var3 < var2; ++var3) {
         String role = var1[var3];
         this.authenticationTokens.put(role, UUID.randomUUID().toString() + "|" + role);
      }

   }

   public String getClusterCallbackURL() {
      return this.getBaseHttpUrl(true) + "/public-rest/v1/cluster/callbackWithResponse";
   }

   public void setRemoteRegistrationStatus(boolean remoteRegistrationSuccessful) {
      this.remoteRegistrationSuccessful = remoteRegistrationSuccessful;
   }

   public boolean isRemoteRegistrationSuccessful() {
      return this.remoteRegistrationSuccessful;
   }

   public String getDeploymentId() {
      return this.deploymentId;
   }

   public void setDeploymentId(String deploymentId) {
      this.deploymentId = deploymentId;
   }

   public void setSSLContext(SSLContext sslContext) {
      this.sslContext = sslContext;
   }

   public SSLContext getSSLContext() {
      return this.sslContext;
   }

   void setAppAuthToken(String appAuthToken) {
      this.appAuthToken = appAuthToken;
   }

   public String getAppAuthToken() {
      return this.appAuthToken;
   }

   public void setDPMEnabled(boolean DPMEnabled) {
      this.DPMEnabled = DPMEnabled;
   }

   public boolean isDPMEnabled() {
      return this.DPMEnabled;
   }

   public void setComponentType(String componentType) {
      this.componentType = componentType;
   }

   public String getComponentType() {
      return this.componentType;
   }

   public boolean isAclEnabled() {
      return this.aclEnabled;
   }

   public void setAclEnabled(boolean aclEnabled) {
      this.aclEnabled = aclEnabled;
   }

   public boolean isRemoteSsoDisabled() {
      return this.remoteSsoDisabled;
   }

   public void setRemoteSsoDisabled(boolean remoteSsoDisabled) {
      this.remoteSsoDisabled = remoteSsoDisabled;
   }

   public boolean isTransientEnv() {
      return Boolean.getBoolean(this.productName + ".transient-env");
   }

   public String getProductName() {
      return this.productName;
   }

   public String getPropertyPrefix() {
      return this.propertyPrefix;
   }

   public String getBaseHttpUrlAttr() {
      return getBaseHttpUrlAttr(this.getProductName());
   }

   public static String getBaseHttpUrlAttr(String productName) {
      return String.format("%s.base.http.url", productName);
   }

   public File getPropertiesFile() {
      return new File(this.getConfigDir(), this.getProductName() + ".properties");
   }

   public static void loadOrReloadConfigs(RuntimeInfo runtimeInfo, Configuration conf) {
      File configFile = runtimeInfo.getPropertiesFile();
      FileReader reader;
      if (configFile.exists()) {
         try {
            reader = new FileReader(configFile);

            try {
               conf.load(reader);
               runtimeInfo.setBaseHttpUrl(conf.get(runtimeInfo.getBaseHttpUrlAttr(), runtimeInfo.getBaseHttpUrl(false)));
               String appAuthToken = conf.get("dpm.appAuthToken", "").trim();
               runtimeInfo.setAppAuthToken(appAuthToken);
               boolean isDPMEnabled = conf.get("dpm.enabled", false);
               runtimeInfo.setDPMEnabled(isDPMEnabled);
               String componentType = conf.get("dpm.componentType", "dc").trim();
               runtimeInfo.setComponentType(componentType);
               boolean skipSsoService = conf.get("dpm.remoteSso.disabled", false);
               runtimeInfo.setRemoteSsoDisabled(skipSsoService);
               String deploymentId = conf.get("dpm.remote.deployment.id", null);
               runtimeInfo.setDeploymentId(deploymentId);
               boolean aclEnabled = conf.get("pipeline.access.control.enabled", false);
               String auth = conf.get("http.authentication", "none");
               if (!aclEnabled || "none".equals(auth) && !isDPMEnabled) {
                  runtimeInfo.setAclEnabled(false);
               } else {
                  runtimeInfo.setAclEnabled(true);
               }
            } catch (Throwable var15) {
               try {
                  reader.close();
               } catch (Throwable var11) {
                  var15.addSuppressed(var11);
               }

               throw var15;
            }

            reader.close();
         } catch (IOException var16) {
            throw new RuntimeException(var16);
         }
      } else {
         LOG.error("Error did not find {}.properties at expected location: {}", runtimeInfo.productName, configFile);
      }

      configFile = new File(runtimeInfo.getDataDir(), "control-hub-pushed.properties");
      if (configFile.exists()) {
         try {
            reader = new FileReader(configFile);

            try {
               conf.load(reader);
            } catch (Throwable var13) {
               try {
                  reader.close();
               } catch (Throwable var12) {
                  var13.addSuppressed(var12);
               }

               throw var13;
            }

            reader.close();
         } catch (IOException var14) {
            LOG.error("Error did not find {} at expected location: {}", "control-hub-pushed.properties", configFile);
         }
      }

      Iterator var17 = conf.getSubSetConfiguration("java.security.").getValues().entrySet().iterator();

      while(var17.hasNext()) {
         Map.Entry entry = (Map.Entry)var17.next();
         Security.setProperty(((String)entry.getKey()).substring("java.security.".length()), (String)entry.getValue());
      }

      addHostNameToNoProxy(conf);
   }

   public static void storeControlHubAttributes(RuntimeInfo runtimeInfo, Map dpmAttributes) {
      if (dpmAttributes != null) {
         Objects.requireNonNull(runtimeInfo);
         dpmAttributes.forEach( (k, v) -> {
            runtimeInfo.setAttribute((String) k, v);
         });
      }

   }

   public static void storeControlHubConfigs(RuntimeInfo runtimeInfo, Map newConfigs) throws IOException {
      File configFile = new File(runtimeInfo.getDataDir(), "control-hub-pushed.properties");
      Properties properties = new Properties();
      if (configFile.exists()) {
         FileReader reader = new FileReader(configFile);

         try {
            properties.load(reader);
         } catch (Throwable var10) {
            try {
               reader.close();
            } catch (Throwable var7) {
               var10.addSuppressed(var7);
            }

            throw var10;
         }

         reader.close();
      }

      Iterator var11 = newConfigs.entrySet().iterator();

      while(var11.hasNext()) {
         Map.Entry entry = (Map.Entry)var11.next();
         if (entry.getValue() == null) {
            properties.remove(entry.getKey());
         } else {
            properties.setProperty((String)entry.getKey(), (String)entry.getValue());
         }
      }

      FileWriter writer = new FileWriter(configFile);

      try {
         properties.store(writer, null);
      } catch (Throwable var9) {
         try {
            writer.close();
         } catch (Throwable var8) {
            var9.addSuppressed(var8);
         }

         throw var9;
      }

      writer.close();
   }

   public synchronized String registerApiGateway(GatewayInfo gatewayInfo) {
      if (this.apiGatewayInfoMap.containsKey(gatewayInfo.getServiceName())) {
         throw new IllegalStateException(Utils.format("Service name {} already registered", new Object[]{gatewayInfo.getServiceName()}));
      } else {
         this.apiGatewayInfoMap.put(gatewayInfo.getServiceName(), gatewayInfo);
         String basePath = gatewayInfo.getNeedGatewayAuth() ? "rest" : "public-rest";
         return Utils.format("{}/{}/v1/gateway/{}", new Object[]{this.getBaseHttpUrl(true), basePath, gatewayInfo.getServiceName()});
      }
   }

   public synchronized void unregisterApiGateway(GatewayInfo gatewayInfo) {
      this.apiGatewayInfoMap.remove(gatewayInfo.getServiceName());
   }

   public GatewayInfo getApiGateway(String serviceName) {
      return (GatewayInfo)this.apiGatewayInfoMap.get(serviceName);
   }

   public boolean isEmbedded() {
      return this.hasAttribute("EMBEDDED") && (Boolean)this.getAttribute("EMBEDDED");
   }

   public boolean isStaticWebDisabled() {
      return this.hasAttribute("DPM_ATTRIBUTE_STATIC_WEB_DISABLED") && (Boolean)this.getAttribute("DPM_ATTRIBUTE_STATIC_WEB_DISABLED");
   }

   public boolean isDefaultTelemetryOptIn() {
      return this.hasAttribute("DPM_ATTRIBUTE_IS_TELEMETRY_DEFAULT_OPT_IN") && (Boolean)this.getAttribute("DPM_ATTRIBUTE_IS_TELEMETRY_DEFAULT_OPT_IN");
   }

   public static void addHostNameToNoProxy(Configuration conf) {
      LOG.info("Attemping to add hostname to proxy");
      String httpNonProxyHosts = System.getProperty("http.nonProxyHosts");
      String hostname = "";

      try {
         hostname = conf.get("http.bindHost", InetAddress.getLocalHost().getCanonicalHostName());
      } catch (UnknownHostException var4) {
         LOG.error("Was unable to detect machine hostname to potentially add to http.nonProxyHosts JVM system property");
         return;
      }

      try {
         if (httpNonProxyHosts != null && httpNonProxyHosts != "") {
            LOG.info("http.nonProxyHosts JVM system property was found, appending hostname {}", hostname);
            System.setProperty("http.nonProxyHosts", System.getProperty("http.nonProxyHosts") + "|" + hostname);
         } else {
            LOG.info("http.nonProxyHosts JVM system property is unset, setting it to hostname {}", hostname);
            System.setProperty("http.nonProxyHosts", hostname);
         }
      } catch (Exception var5) {
         LOG.error("Failed to set http.nonProxyHosts JVM system property variable", var5);
      }

   }

   private static void checkOutputDirs(List dirs, int fileSize) {
      byte[] data = new byte[fileSize];
      (new Random()).nextBytes(data);
      boolean status = true;

      String dir;
      for(Iterator var4 = dirs.iterator(); var4.hasNext(); status &= tryWriteAndDelete(dir, data)) {
         dir = (String)var4.next();
      }

      if (!status) {
         LOG.warn("Error checking output directories. Cannot write and/or delete files");
      }

   }

   private static boolean tryWriteAndDelete(String directory, byte[] data) {
      boolean status = true;
      String fileName = "test-" + UUID.randomUUID() + ".bin";
      Path fullPath = Paths.get(directory, fileName);

      try {
         FileOutputStream file = new FileOutputStream(fullPath.toString());

         try {
            file.write(data);
         } catch (Throwable var10) {
            try {
               file.close();
            } catch (Throwable var9) {
               var10.addSuppressed(var9);
            }

            throw var10;
         }

         file.close();
      } catch (IOException var11) {
         status = false;
         LOG.warn("Checking access to output directory '{}'. Failed to write file: {}", directory, var11);
      }

      try {
         Files.deleteIfExists(fullPath);
      } catch (IOException var8) {
         status = false;
         LOG.warn("Checking access to output directory '{}'. Failed to delete file: {}", directory, var8);
      }

      return status;
   }
}
