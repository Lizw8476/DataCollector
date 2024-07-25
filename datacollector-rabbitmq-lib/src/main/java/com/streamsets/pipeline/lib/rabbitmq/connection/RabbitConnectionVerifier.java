package com.streamsets.pipeline.lib.rabbitmq.connection;

import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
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
import com.streamsets.pipeline.lib.connection.rabbitmq.RabbitConnection;
import com.streamsets.pipeline.lib.connection.rabbitmq.RabbitConnectionGroups;
import com.streamsets.pipeline.lib.rabbitmq.common.RabbitUtil;
import com.streamsets.pipeline.lib.rabbitmq.config.Errors;
import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;

@StageDef(
   version = 1,
   label = "RabbitMQ Connection Verifier",
   description = "Verifies connections for RabbitMQ",
   upgraderDef = "upgrader/RabbitConnectionVerifier.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(RabbitConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_RABBITMQ",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class RabbitConnectionVerifier extends ConnectionVerifier {
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_RABBITMQ",
      label = "Connection",
      displayPosition = -500,
      group = "#0",
      defaultValue = "MANUAL"
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public RabbitConnection connection;
   private ConnectionFactory factory;

   public void setFactory(ConnectionFactory factory) {
      this.factory = factory;
   }

   protected List initConnection() {
      List issues = new ArrayList();
      this.verifyUri(issues);
      if (issues.isEmpty()) {
         this.verifyCanConnect(issues);
      }

      return issues;
   }

   private void verifyCanConnect(List issues) {
      if (this.factory == null) {
         this.factory = RabbitUtil.createConnectionFactory(this.connection);
      }

      Connection testConnection = null;

      try {
         testConnection = this.factory.newConnection();
      } catch (Exception var13) {
         String reason = var13.getCause() == null ? var13.toString() : var13.getCause().toString();
         issues.add(((Source.Context)this.getContext()).createConfigIssue(RabbitConnectionGroups.RABBITMQ.getLabel(), "connection.uri", Errors.RABBITMQ_01, new Object[]{reason}));
      } finally {
         if (testConnection != null) {
            try {
               testConnection.close();
            } catch (IOException var12) {
            }
         }

      }

   }

   private void verifyUri(List issues) {
      try {
         URI uri = URI.create(this.connection.uri);
         if (!uri.getScheme().equals("amqp") && !uri.getScheme().equals("amqps")) {
            throw new IllegalStateException("URI scheme is not 'amqp' or 'amqps'.");
         }
      } catch (Exception var4) {
         String reason = var4.getCause() == null ? var4.toString() : var4.getCause().toString();
         issues.add(((Source.Context)this.getContext()).createConfigIssue(RabbitConnectionGroups.RABBITMQ.getLabel(), "connection.uri", Errors.RABBITMQ_03, new Object[]{reason}));
      }

   }
}
