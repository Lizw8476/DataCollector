package com.streamsets.pipeline.lib.pulsar.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigIssue;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.pulsar.connection.PulsarConnection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.apache.pulsar.client.api.ClientBuilder;
import org.apache.pulsar.client.api.PulsarClient;
import org.apache.pulsar.client.api.PulsarClientException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BasePulsarConfig {
   private static final Logger LOG = LoggerFactory.getLogger(BasePulsarConfig.class);
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_PULSAR",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "PULSAR",
      displayPosition = -500
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public PulsarConnection connection;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Keep Alive Interval (ms)",
      description = "How often to check whether the connections are still alive",
      displayPosition = 30,
      defaultValue = "30000",
      min = 0L,
      max = 60000L,
      group = "PULSAR"
   )
   public int keepAliveInterval;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Operation Timeout (ms)",
      description = "Pulsar operations will be retried until this interval, after which the operation will be marked as failed",
      displayPosition = 40,
      defaultValue = "30000",
      min = 0L,
      max = 60000L,
      group = "PULSAR"
   )
   public int operationTimeout;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      label = "Pulsar Configuration Properties",
      displayPosition = 999,
      group = "ADVANCED"
   )
   public Map properties = new HashMap();
   private PulsarClient client;
   private String configPrefix = "pulsarConfig";

   public BasePulsarConfig() {
   }

   public BasePulsarConfig(PulsarConnection connection) {
      this.connection = connection;
   }

   public void setConfigPrefix(String configPrefix) {
      this.configPrefix = configPrefix;
   }

   public List init(Stage.Context context) {
      List issues = new ArrayList();
      this.checkAuthConfiguration(context, issues);
      if (issues.isEmpty()) {
         try {
            ClientBuilder clientBuilder = PulsarClient.builder();
            PulsarSecurityUtils.configurePulsarBuilder(context, this.connection, clientBuilder);
            this.client = clientBuilder.serviceUrl(this.connection.serviceURL.get()).keepAliveInterval(this.keepAliveInterval, TimeUnit.MILLISECONDS).operationTimeout(this.operationTimeout, TimeUnit.MILLISECONDS).build();
         } catch (StageException var4) {
            LOG.error(var4.toString());
            issues.add(this.stageExceptionToConfigIssue(context, var4));
         } catch (PulsarClientException var5) {
            LOG.info(Utils.format(PulsarErrors.PULSAR_00.getMessage(), new Object[]{this.connection.serviceURL.get()}), var5);
            issues.add(context.createConfigIssue(PulsarGroups.PULSAR.name(), this.getAbsoluteConfigPath("connection.serviceURL"), PulsarErrors.PULSAR_00, new Object[]{this.connection.serviceURL.get(), var5.toString()}));
         }
      }

      return issues;
   }

   ConfigIssue stageExceptionToConfigIssue(Stage.Context context, StageException e) throws StageException {
      String configGroup;
      String configPath;
      switch ((PulsarErrors)e.getErrorCode()) {
         case PULSAR_11:
         case PULSAR_12:
            configGroup = PulsarGroups.SECURITY.name();
            configPath = this.getAbsoluteConfigPath("connection.caCertPem");
            break;
         case PULSAR_13:
         case PULSAR_14:
            configGroup = PulsarGroups.SECURITY.name();
            configPath = this.getAbsoluteConfigPath("connection.clientCertPem");
            break;
         case PULSAR_15:
         case PULSAR_16:
            configGroup = PulsarGroups.SECURITY.name();
            configPath = this.getAbsoluteConfigPath("connection.clientKeyPem");
            break;
         case PULSAR_26:
            configGroup = PulsarGroups.SECURITY.name();
            configPath = this.getAbsoluteConfigPath("connection.jwtToken");
            break;
         case PULSAR_27:
            configGroup = PulsarGroups.SECURITY.name();
            configPath = this.getAbsoluteConfigPath("connection.issuerUrl");
            break;
         case PULSAR_28:
            configGroup = PulsarGroups.SECURITY.name();
            configPath = this.getAbsoluteConfigPath("connection.credentialsUrl");
            break;
         default:
            throw e;
      }

      return context.createConfigIssue(configGroup, configPath, e.getErrorCode(), e.getParams());
   }

   public void destroy() {
      if (this.client != null) {
         try {
            this.client.close();
         } catch (Exception var2) {
            LOG.warn("Cloud not close Pulsar client: ", var2);
         }
      }

   }

   public PulsarClient getClient() {
      return this.client;
   }

   private void checkAuthConfiguration(Stage.Context context, List issues) {
      if (this.connection.jwtAuthEnabled && this.connection.tlsAuthEnabled) {
         issues.add(context.createConfigIssue(PulsarGroups.SECURITY.name(), this.getAbsoluteConfigPath("connection.jwtAuthEnabled"), PulsarErrors.PULSAR_29, new Object[0]));
      } else if (this.connection.useOauth && (this.connection.jwtAuthEnabled || this.connection.tlsAuthEnabled)) {
         issues.add(context.createConfigIssue(PulsarGroups.SECURITY.name(), this.getAbsoluteConfigPath("connection.useOauth"), PulsarErrors.PULSAR_29, new Object[0]));
      }

   }

   private String getAbsoluteConfigPath(String configPath) {
      return this.configPrefix.isEmpty() ? configPath : this.configPrefix + "." + configPath;
   }
}
