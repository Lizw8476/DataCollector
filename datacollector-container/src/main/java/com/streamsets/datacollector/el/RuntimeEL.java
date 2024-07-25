package com.streamsets.datacollector.el;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.ElConstant;
import com.streamsets.pipeline.api.ElFunction;
import com.streamsets.pipeline.api.ElParam;
import com.streamsets.pipeline.api.el.SdcEL;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileReader;
import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Collections;
import java.util.Iterator;
import java.util.Properties;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.FailableSupplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RuntimeEL {
   private static final Logger LOG = LoggerFactory.getLogger(RuntimeEL.class);
   private static final String RUNTIME_CONF_LOCATION_KEY = "runtime.conf.location";
   private static final String RUNTIME_CONF_LOCATION_DEFAULT = "embedded";
   private static final String RUNTIME_CONF_PREFIX = "runtime.conf_";
   private static Properties RUNTIME_CONF_PROPS = null;
   private static String AUTH_TOKEN = null;
   private static String HOSTNAME = null;
   private static String SDC_ID = null;
   private static RuntimeInfo runtimeInfo;
   private static boolean initialized = false;
   @VisibleForTesting
   static FailableSupplier localHostSupplier = InetAddress::getLocalHost;
   private static final String LOCAL_HOSTNAME_DEFAULT = "localhost";
   @ElConstant(
      name = "NULL",
      description = "NULL value"
   )
   public static final Object NULL = null;

   private RuntimeEL() {
   }

   public static void checkInitialized() {
      if (!initialized) {
         throw new IllegalArgumentException("Runtime information not available");
      }
   }

   @ElFunction(
      prefix = "runtime",
      name = "conf",
      description = "Retrieves the value of the config property from sdc runtime configuration"
   )
   public static String conf(@ElParam("conf") String conf) {
      checkInitialized();
      String value = null;
      if (RUNTIME_CONF_PROPS != null) {
         value = RUNTIME_CONF_PROPS.getProperty(conf);
      }

      if (value == null) {
         throw new IllegalArgumentException(Utils.format("Could not resolve property '{}'", new Object[]{conf}));
      } else {
         return value;
      }
   }

   @ElFunction(
      prefix = "runtime",
      name = "loadResource",
      description = "Loads the contents of a file under the Data Collector resources directory. If restricted is set to 'true', the file must be readable only by its owner."
   )
   public static String loadResource(@ElParam("fileName") String fileName, @ElParam("restricted") boolean restricted) {
      checkInitialized();
      String r = loadResourceRaw(fileName, restricted);
      return r != null ? r.trim() : null;
   }

   @ElFunction(
      prefix = "runtime",
      name = "loadResourceRaw",
      description = "Loads the contents of a file including any leading and trailing whitespace under the Data Collector resources directory. If restricted is set to 'true', the file must be readable only by its owner."
   )
   public static synchronized String loadResourceRaw(@ElParam("fileName") String fileName, @ElParam("restricted") boolean restricted) {
      checkInitialized();
      String resource = null;

      try {
         if (fileName != null && !fileName.isEmpty()) {
            File file = new File(runtimeInfo.getResourcesDir(), fileName);
            if (!file.exists()) {
               throw new IllegalArgumentException(Utils.format("File not found: '{}'", new Object[]{file}));
            }

            if (file.isFile() && restricted) {
               Set permissions = Files.getPosixFilePermissions(file.toPath());
               if (permissions.contains(PosixFilePermission.GROUP_READ) || permissions.contains(PosixFilePermission.OTHERS_READ) || permissions.contains(PosixFilePermission.GROUP_WRITE) || permissions.contains(PosixFilePermission.OTHERS_WRITE)) {
                  throw new IllegalArgumentException(Utils.format("File '{}' should be owner read/write only", new Object[]{file}));
               }
            }

            byte[] bytes = Files.readAllBytes(file.toPath());
            resource = new String(bytes, StandardCharsets.UTF_8);
         }
      } catch (IllegalArgumentException var5) {
         throw var5;
      } catch (Exception var6) {
         LOG.warn("Could not load resource '{}': {}", new Object[]{fileName, var6.toString(), var6});
      }

      return resource;
   }

   private static String getLocalHostname(Configuration configuration) {
      String hostname = configuration.get("http.bindHost", "");
      if (!StringUtils.isEmpty(hostname)) {
         return hostname;
      } else {
         try {
            return ((InetAddress)localHostSupplier.get()).getCanonicalHostName();
         } catch (Throwable var3) {
            LOG.warn("Error getting local hostname: {}", var3.getMessage());
            return "localhost";
         }
      }
   }

   public static void loadRuntimeConfiguration(RuntimeInfo runtimeInfo) throws IOException {
      RuntimeEL.runtimeInfo = runtimeInfo;
      initialized = true;
      Configuration configuration = new Configuration();
      File configFile = runtimeInfo.getPropertiesFile();
      if (configFile.exists()) {
         try {
            FileReader reader = new FileReader(configFile);

            try {
               configuration.load(reader);
            } catch (Throwable var7) {
               try {
                  reader.close();
               } catch (Throwable var6) {
                  var7.addSuppressed(var6);
               }

               throw var7;
            }

            reader.close();
         } catch (IOException var8) {
            LOG.error("Error loading configuration file {} : {}", configFile, var8.getMessage());
            throw new RuntimeException(var8);
         }

         AUTH_TOKEN = runtimeInfo.getAppAuthToken();
         HOSTNAME = getLocalHostname(configuration);
         SDC_ID = SdcEL.getId();
         RUNTIME_CONF_PROPS = new Properties();
         String runtimeConfLocation = configuration.get("runtime.conf.location", "embedded");
         if (runtimeConfLocation.equals("embedded")) {
            Iterator var4 = configuration.getNames().iterator();

            while(var4.hasNext()) {
               String confName = (String)var4.next();
               if (confName.startsWith("runtime.conf_")) {
                  RUNTIME_CONF_PROPS.put(confName.substring("runtime.conf_".length()).trim(), configuration.get(confName, ""));
               }
            }
         } else {
            Path path = Paths.get(runtimeConfLocation);
            if (path.isAbsolute()) {
               readRuntimeConfLocation(null, runtimeConfLocation);
            } else {
               readRuntimeConfLocation(runtimeInfo.getConfigDir(), runtimeConfLocation);
            }
         }
      } else {
         LOG.error("Error did not find {}.properties at expected location: {}", runtimeInfo.getProductName(), configFile);
      }

   }

   public static void readRuntimeConfLocation(String parent, String child) throws IOException {
      File runtimeConfFile = null;
      if (null == parent) {
         runtimeConfFile = new File(child);
      } else {
         runtimeConfFile = new File(parent, child);
      }

      try {
         FileInputStream fileInputStream = new FileInputStream(runtimeConfFile);

         try {
            RUNTIME_CONF_PROPS.load(fileInputStream);
            Iterator var4 = RUNTIME_CONF_PROPS.stringPropertyNames().iterator();

            while(var4.hasNext()) {
               String key = (String)var4.next();
               RUNTIME_CONF_PROPS.setProperty(key, Configuration.createRef(RUNTIME_CONF_PROPS.getProperty(key)).getValue());
            }
         } catch (Throwable var7) {
            try {
               fileInputStream.close();
            } catch (Throwable var6) {
               var7.addSuppressed(var6);
            }

            throw var7;
         }

         fileInputStream.close();
      } catch (IOException var8) {
         LOG.error("Could not read '{}': {}", new Object[]{runtimeConfFile.getAbsolutePath(), var8.toString(), var8});
         throw var8;
      }
   }

   @ElFunction(
      prefix = "sdc",
      name = "authToken",
      description = "Returns the auth token of this data collector"
   )
   public static String authToken() {
      checkInitialized();
      return AUTH_TOKEN;
   }

   public static Set<Object> getRuntimeConfKeys() {
      return RUNTIME_CONF_PROPS != null ? RUNTIME_CONF_PROPS.keySet() : Collections.emptySet();
   }

   @ElFunction(
      prefix = "sdc",
      name = "hostname",
      description = "Return hostname where SDC runs"
   )
   public static String hostname() {
      checkInitialized();
      return HOSTNAME;
   }

   @ElFunction(
      prefix = "sdc",
      name = "id",
      description = "Returns the unique ID for the SDC"
   )
   public static String sdcId() {
      checkInitialized();
      return SDC_ID;
   }

   @ElFunction(
      prefix = "runtime",
      name = "availableProcessors",
      description = "Returns the number of CPU cores as reported by Java"
   )
   public static int availableProcessors() {
      checkInitialized();
      return Runtime.getRuntime().availableProcessors();
   }

   @ElFunction(
      prefix = "runtime",
      name = "resourcesDirPath",
      description = "Returns the full path to the directory for runtime resource files"
   )
   public static String resourcesDirPath() {
      checkInitialized();
      return runtimeInfo.getResourcesDir();
   }
}
