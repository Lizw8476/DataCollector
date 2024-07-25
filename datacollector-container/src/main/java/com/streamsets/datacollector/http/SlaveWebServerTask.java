package com.streamsets.datacollector.http;

import com.streamsets.datacollector.activation.Activation;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.main.UserGroupManager;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.File;
import java.nio.file.Paths;
import java.util.Set;
import javax.inject.Inject;
import org.eclipse.jetty.util.ssl.SslContextFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SlaveWebServerTask extends DataCollectorWebServerTask {
   private Configuration conf;
   static final String HTTPS_WORKER_KEYSTORE_PATH = "https.cluster.keystore.path";
   private static final String HTTPS_WORKER_KEYSTORE_PATH_DEFAULT = "/opt/security/jks/sdc-keystore.jks";
   static final String HTTPS_WORKER_KEYSTORE_PASSWORD = "https.cluster.keystore.password";
   private static final String HTTPS_WORKER_KEYSTORE_PASSWORD_DEFAULT = "${file(\"/opt/security/jks/keystore-password.txt\")}";
   static final String HTTPS_WORKER_TRUSTSTORE_PATH = "https.cluster.truststore.path";
   private static final String HTTPS_WORKER_TRUSTSTORE_PATH_DEFAULT = null;
   static final String HTTPS_WORKER_TRUSTSTORE_PASSWORD = "https.cluster.truststore.password";
   private static final String HTTPS_WORKER_TRUSTSTORE_PASSWORD_DEFAULT = null;
   private static final Logger LOG = LoggerFactory.getLogger(SlaveWebServerTask.class);

   @Inject
   public SlaveWebServerTask(BuildInfo buildInfo, RuntimeInfo runtimeInfo, Configuration conf, Activation activation,
                             Set<ContextConfigurator> contextConfigurators,
                             Set<WebAppProvider> webAppProviders, UserGroupManager userGroupManager) {
      super(buildInfo, runtimeInfo, conf, activation, contextConfigurators, webAppProviders, userGroupManager);
      this.conf = conf;
   }

   protected SslContextFactory.Server createSslContextFactory() {
      SslContextFactory.Server sslContextFactory = new SslContextFactory.Server();
      File keyStore = this.getWorkerHttpsKeystore();
      if (!keyStore.exists()) {
         throw new IllegalStateException(Utils.format("Keystore file '{}' does not exist on worker", new Object[]{keyStore.getPath()}));
      } else {
         String password = this.conf.get("https.cluster.keystore.password", "${file(\"/opt/security/jks/keystore-password.txt\")}").trim();
         sslContextFactory.setKeyStorePath(keyStore.getPath());
         sslContextFactory.setKeyStorePassword(password);
         sslContextFactory.setKeyManagerPassword(password);
         File trustStoreFile = this.getWorkerHttpsTruststore();
         if (trustStoreFile != null) {
            if (!trustStoreFile.exists()) {
               throw new IllegalStateException(Utils.format("Truststore file: '{}' doesn't exist on worker", new Object[]{trustStoreFile.getPath()}));
            }

            sslContextFactory.setTrustStorePath(trustStoreFile.getPath());
            String truststorePassword = (String)Utils.checkNotNull(this.conf.get("https.cluster.truststore.password", HTTPS_WORKER_TRUSTSTORE_PASSWORD_DEFAULT), "https.cluster.truststore.password");
            sslContextFactory.setTrustStorePassword(truststorePassword.trim());
         }

         return sslContextFactory;
      }
   }

   protected String getComponentId(Configuration appConfiguration) {
      return this.getRuntimeInfo().getMasterSDCId();
   }

   private File getWorkerHttpsKeystore() {
      String httpsKeystorePath = this.conf.get("https.cluster.keystore.path", "/opt/security/jks/sdc-keystore.jks");
      if (httpsKeystorePath != null && !httpsKeystorePath.trim().isEmpty()) {
         if (Paths.get(httpsKeystorePath).isAbsolute()) {
            return (new File(httpsKeystorePath)).getAbsoluteFile();
         } else {
            throw new IllegalStateException(Utils.format("Path to worker keystore file: '{}' should be in absolute location", new Object[]{httpsKeystorePath}));
         }
      } else {
         throw new IllegalStateException(Utils.format("Keystore config: '{}' is not set on worker", new Object[]{"https.cluster.keystore.path"}));
      }
   }

   private File getWorkerHttpsTruststore() {
      String httpsTruststorePath = this.conf.get("https.cluster.truststore.path", HTTPS_WORKER_TRUSTSTORE_PATH_DEFAULT);
      if (httpsTruststorePath != null && !httpsTruststorePath.trim().isEmpty()) {
         if (Paths.get(httpsTruststorePath).isAbsolute()) {
            return (new File(httpsTruststorePath)).getAbsoluteFile();
         } else {
            throw new IllegalStateException(Utils.format("Path to worker truststore file: '{}' should be in absolute location", new Object[]{httpsTruststorePath}));
         }
      } else {
         LOG.info(Utils.format("Truststore config '{}' is not set on worker, will pickup truststore from $JAVA_HOME/jre/lib/security/cacerts", new Object[]{"https.cluster.truststore.path"}));
         return null;
      }
   }
}
