package com.streamsets.pipeline.stage.origin.opcua;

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
import com.streamsets.pipeline.lib.opcuaclient.connection.OpcUaClientConnection;
import com.streamsets.pipeline.lib.opcuaclient.connection.OpcUaClientConnectionGroups;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import org.eclipse.milo.opcua.sdk.client.OpcUaClient;
import org.eclipse.milo.opcua.stack.core.security.SecurityPolicy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@StageDef(
   version = 3,
   label = "OPC UA Client Connection Verifier",
   description = "Verifies connection to UPC UA Server",
   upgraderDef = "upgrader/OpcUaClientConnectionVerifierUpgrader.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(OpcUaClientConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_OPC_UA_CLIENT",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class OpcUaClientConnectionVerifier extends ConnectionVerifier {
   private static final int MAX_CHUNK_SIZE = 65536;
   private static final int MAX_CHUNK_COUNT = 32;
   private static final int MAX_MESSAGE_SIZE = 2097152;
   private static final int MAX_RECURSION_DEPTH = 128;
   private static final int REQUEST_TIMEOUT_SERVER_OPCUA = 5000;
   private static final int SESSION_TIMEOUT_SERVER_OPCUA = 120000;
   private static final Logger LOG = LoggerFactory.getLogger(OpcUaClientConnectionVerifier.class);
   private static final String SSL_CONFIG_PREFIX = "conf.connection.tlsConfig.";
   private OpcUaClient opcUaClient;
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_OPC_UA_CLIENT",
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
   public OpcUaClientConnection connection;

   protected OpcUaClientConnection getConnection() {
      return this.connection;
   }

   protected List initConnection() {
      return this.init();
   }

   protected void destroyConnection() {
      if (this.opcUaClient != null) {
         try {
            this.opcUaClient.disconnect().get();
         } catch (ExecutionException | InterruptedException var2) {
            LOG.error("Failed during OPC UA Client disconnect call: {}", var2.getMessage());
         }
      }

   }

   public List init() {
      List issues = new ArrayList();
      SecurityPolicy securityPolicy = this.connection.securityPolicy.getSecurityPolicy();
      if (!securityPolicy.equals(SecurityPolicy.None) && !this.connection.tlsConfig.isEnabled()) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.SECURITY.name(), "conf.connection.tlsConfig.tlsEnabled", Errors.OPC_UA_06, new Object[]{this.connection.securityPolicy.getLabel()}));
      }

      if (issues.isEmpty()) {
         if (this.connection.tlsConfig.isEnabled()) {
            this.connection.tlsConfig.init(this.getContext(), Groups.SECURITY.name(), "conf.connection.tlsConfig.", issues);
         }

         try {
            OpcUaClientSourceConfigBean conf = new OpcUaClientSourceConfigBean();
            conf.connection = this.connection;
            conf.encodingLimitsConf = new OpcUaClientSourceEncodingLimitsBean();
            conf.encodingLimitsConf.maxChunkCount = 32;
            conf.encodingLimitsConf.maxChunkSize = 65536;
            conf.encodingLimitsConf.maxMessageSize = 2097152;
            conf.encodingLimitsConf.maxRecursionDepth = 128;
            conf.requestTimeoutMillis = 5000;
            conf.sessionTimeoutMillis = 120000;
            this.opcUaClient = OpcUaClientUtils.createClient(conf);
            this.opcUaClient.connect().get();
         } catch (Exception var4) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.OPC_UA.name(), "conf.resourceUrl", Errors.OPC_UA_02, new Object[]{var4.getLocalizedMessage()}));
         }
      }

      return issues;
   }
}
