package com.streamsets.pipeline.lib.kafka.connection;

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
import com.streamsets.pipeline.lib.kafka.KafkaErrors;
import com.streamsets.pipeline.lib.kafka.KafkaSecurityUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.KafkaAdminClient;
import org.apache.kafka.clients.admin.ListTopicsResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@StageDef(
   version = 1,
   label = "Kafka Connection Verifier",
   description = "Verifies connections for Kafka",
   upgraderDef = "upgrader/KafkaConnectionVerifierUpgrader.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(KafkaConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_KAFKA",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class KafkaConnectionVerifier extends ConnectionVerifier {
   private static final Logger LOG = LoggerFactory.getLogger(KafkaConnection.class);
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_KAFKA",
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
   public KafkaConnection connection;

   protected List initConnection() {
      List issues = new ArrayList();
      Properties props = new Properties();
      props.setProperty("bootstrap.servers", this.connection.metadataBrokerList);
      Map securityProperties = new HashMap();
      KafkaSecurityUtil.addSecurityConfigs(this.connection.securityConfig, securityProperties, false);
      Objects.requireNonNull(props);
      securityProperties.forEach(props::setProperty);

      try {
         AdminClient client = KafkaAdminClient.create(props);

         try {
            ListTopicsResult topics = client.listTopics();
            topics.names().get();
         } catch (Throwable var8) {
            if (client != null) {
               try {
                  client.close();
               } catch (Throwable var7) {
                  var8.addSuppressed(var7);
               }
            }

            throw var8;
         }

         if (client != null) {
            client.close();
         }
      } catch (Exception var9) {
         LOG.debug(KafkaErrors.KAFKA_67.getMessage(), new Object[]{this.connection.metadataBrokerList, var9.getMessage(), var9});
         issues.add(((Source.Context)this.getContext()).createConfigIssue("KAFKA", "connection", KafkaErrors.KAFKA_67, new Object[]{var9.toString(), var9}));
      }

      return issues;
   }
}
