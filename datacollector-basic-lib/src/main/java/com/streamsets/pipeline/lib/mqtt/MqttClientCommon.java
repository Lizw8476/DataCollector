package com.streamsets.pipeline.lib.mqtt;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.lib.tls.TlsConfigBean;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import javax.net.ssl.SSLContext;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttClientPersistence;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.eclipse.paho.client.mqttv3.persist.MqttDefaultFilePersistence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MqttClientCommon {
   private static final Logger LOG = LoggerFactory.getLogger(MqttClientCommon.class);
   private static final String SSL_CONFIG_PREFIX = "commonConf.tlsConfig.";
   private final MqttClientConfigBean commonConf;
   private MqttClient mqttClient;

   public MqttClientCommon(MqttClientConfigBean commonConf) {
      this.commonConf = commonConf;
   }

   public void init(Stage.Context context, List issues) {
      if (this.commonConf.connection.tlsConfig.isEnabled()) {
         this.commonConf.connection.tlsConfig.init(context, Groups.TLS.name(), "commonConf.tlsConfig.", issues);
      }

   }

   public MqttClient createMqttClient(MqttCallback mqttCallback) throws MqttException {
      MqttClientPersistence clientPersistence = this.commonConf.persistenceMechanism == MqttPersistenceMechanism.MEMORY ? new MemoryPersistence() : new MqttDefaultFilePersistence(this.commonConf.dataDir);

      MqttClient var5;
      try {
         String[] brokerUrls = this.commonConf.connection.brokerUrl.split(",");
         this.mqttClient = new MqttClient(brokerUrls[0], this.commonConf.connection.clientId, (MqttClientPersistence)clientPersistence);
         this.mqttClient.setCallback(mqttCallback);
         MqttConnectOptions connOpts = new MqttConnectOptions();
         connOpts.setCleanSession(this.commonConf.cleanSession);
         connOpts.setKeepAliveInterval(this.commonConf.keepAlive);
         if (brokerUrls.length > 1) {
            connOpts.setServerURIs(brokerUrls);
         }

         if (this.commonConf.connection.useAuth) {
            connOpts.setUserName(this.commonConf.connection.username.get());
            connOpts.setPassword(this.commonConf.connection.password.get().toCharArray());
         }

         this.configureSslContext(this.commonConf.connection.tlsConfig, connOpts);
         this.mqttClient.connect(connOpts);
         var5 = this.mqttClient;
      } catch (Throwable var7) {
         if (clientPersistence != null) {
            try {
               ((MqttClientPersistence)clientPersistence).close();
            } catch (Throwable var6) {
               var7.addSuppressed(var6);
            }
         }

         throw var7;
      }

      if (clientPersistence != null) {
         ((MqttClientPersistence)clientPersistence).close();
      }

      return var5;
   }

   private void configureSslContext(TlsConfigBean conf, MqttConnectOptions connOpts) {
      try {
         URI vURI = new URI(this.commonConf.connection.brokerUrl.split(",")[0]);
         if (vURI.getScheme().equals("ssl")) {
            SSLContext sslContext = conf.getSslContext();
            if (sslContext != null) {
               connOpts.setSocketFactory(sslContext.getSocketFactory());
            }
         }

      } catch (URISyntaxException var5) {
         throw new IllegalArgumentException(this.commonConf.connection.brokerUrl.split(",")[0]);
      }
   }

   public void destroy() {
      if (this.mqttClient != null) {
         try {
            this.mqttClient.close();
         } catch (MqttException var2) {
            LOG.debug("Failed to close MQTT Client");
         }
      }

   }
}
