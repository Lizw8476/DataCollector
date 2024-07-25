package com.streamsets.pipeline.stage.origin.mqtt.connection;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionVerifier;
import com.streamsets.pipeline.api.ConnectionVerifierDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.lib.mqtt.Errors;
import com.streamsets.pipeline.lib.mqtt.connection.MqttConnection;
import com.streamsets.pipeline.lib.mqtt.connection.MqttConnectionGroups;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;
import javax.net.ssl.SSLContext;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@StageDef(
   version = 1,
   label = "MQTT Connection Verifier",
   description = "Verifies connections for MQTT",
   upgraderDef = "upgrader/MqttConnectionUpgrader.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(MqttConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_MQTT",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class MqttConnectionVerifier extends ConnectionVerifier {
   private static final Logger LOG = LoggerFactory.getLogger(MqttConnectionVerifier.class);
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_MQTT",
      defaultValue = "MANUAL",
      label = "Connection"
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public MqttConnection connection;

   protected List initConnection() {
      List issues = new ArrayList();
      String[] brokerUrls = this.connection.brokerUrl.split(",");

      try {
         MqttClient mqttClient = new MqttClient(brokerUrls[0], this.connection.clientId, new MemoryPersistence());

         try {
            MqttConnectOptions connOpts = new MqttConnectOptions();
            if (this.connection.useAuth) {
               connOpts.setUserName(this.connection.username.get());
               connOpts.setPassword(this.connection.password.get().toCharArray());
            }

            if (brokerUrls.length > 1) {
               connOpts.setServerURIs(brokerUrls);
            }

            URI vURI = new URI(brokerUrls[0]);
            if (vURI.getScheme().equals("ssl")) {
               SSLContext sslContext = this.connection.tlsConfig.getSslContext();
               if (sslContext != null) {
                  connOpts.setSocketFactory(sslContext.getSocketFactory());
               }
            }

            mqttClient.connect(connOpts);
            mqttClient.disconnect();
         } catch (Throwable var8) {
            try {
               mqttClient.close();
            } catch (Throwable var7) {
               var8.addSuppressed(var7);
            }

            throw var8;
         }

         mqttClient.close();
      } catch (URISyntaxException | MqttException var9) {
         LOG.debug(Errors.MQTT_04.getMessage(), var9.getMessage(), var9);
         issues.add(((Source.Context)this.getContext()).createConfigIssue("MQTT", "connection", Errors.MQTT_04, new Object[]{var9.toString()}));
      }

      return issues;
   }
}
