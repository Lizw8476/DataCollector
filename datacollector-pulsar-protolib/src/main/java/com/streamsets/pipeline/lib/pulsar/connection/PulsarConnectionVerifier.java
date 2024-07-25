package com.streamsets.pipeline.lib.pulsar.connection;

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
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.pulsar.config.BasePulsarConfig;
import com.streamsets.pipeline.lib.pulsar.config.PulsarErrors;
import com.streamsets.pipeline.lib.pulsar.config.PulsarGroups;
import java.util.ArrayList;
import java.util.List;
import org.apache.pulsar.client.api.Producer;
import org.apache.pulsar.client.api.PulsarClient;
import org.apache.pulsar.client.api.PulsarClientException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@StageDef(
   version = 2,
   label = "Apache Pulsar Connection Verifier",
   description = "Verifies connections for Apache Pulsar",
   upgraderDef = "upgrader/PulsarConnectionVerifier.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(PulsarConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_PULSAR",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class PulsarConnectionVerifier extends ConnectionVerifier {
   private static final Logger LOG = LoggerFactory.getLogger(PulsarConnectionVerifier.class);
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_PULSAR",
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
   public PulsarConnection connection;

   protected List initConnection() {
      BasePulsarConfig pulsarConfig = new BasePulsarConfig(this.connection);
      pulsarConfig.setConfigPrefix("");
      pulsarConfig.keepAliveInterval = 30000;
      pulsarConfig.operationTimeout = 30000;
      List issues = new ArrayList(pulsarConfig.init(this.getContext()));
      if (issues.isEmpty()) {
         try {
            PulsarClient client = pulsarConfig.getClient();

            try {
               Producer producer = client.newProducer().topic("connection-validation-topic").create();

               try {
                  if (!producer.isConnected()) {
                     throw new PulsarClientException("Producer was not connected.");
                  }
               } catch (Throwable var9) {
                  if (producer != null) {
                     try {
                        producer.close();
                     } catch (Throwable var8) {
                        var9.addSuppressed(var8);
                     }
                  }

                  throw var9;
               }

               if (producer != null) {
                  producer.close();
               }
            } catch (Throwable var10) {
               if (client != null) {
                  try {
                     client.close();
                  } catch (Throwable var7) {
                     var10.addSuppressed(var7);
                  }
               }

               throw var10;
            }

            if (client != null) {
               client.close();
            }
         } catch (PulsarClientException var11) {
            LOG.info(Utils.format(PulsarErrors.PULSAR_00.getMessage(), new Object[]{this.connection.serviceURL}), var11);
            issues.add(((Source.Context)this.getContext()).createConfigIssue(PulsarGroups.PULSAR.name(), "connection.serviceURL", PulsarErrors.PULSAR_00, new Object[]{this.connection.serviceURL.get(), var11.toString()}));
         }
      }

      return issues;
   }
}
