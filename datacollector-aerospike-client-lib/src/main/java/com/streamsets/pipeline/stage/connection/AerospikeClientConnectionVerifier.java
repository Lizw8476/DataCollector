package com.streamsets.pipeline.stage.connection;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionVerifier;
import com.streamsets.pipeline.api.ConnectionVerifierDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.stage.aerospikeclient.AerospikeClientConnection;
import com.streamsets.pipeline.stage.aerospikeclient.AerospikeConnectionGroups;
import java.util.ArrayList;
import java.util.List;

@StageDef(
   version = 1,
   label = "Aerospike Connection Verifier",
   description = "Verifies connections for Aerospike",
   upgraderDef = "upgrader/AerospikeConnectionVerifierUpgrader.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(AerospikeConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_AEROSPIKE",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class AerospikeClientConnectionVerifier extends ConnectionVerifier {
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_AEROSPIKE",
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
   public AerospikeClientConnection aerospikeClientConnection;

   protected List initConnection() {
      List configIssues = new ArrayList();
      Stage.Context context = this.getContext();
      AerospikeClientConnectionUtils.verifyAerospikeConnection(this.aerospikeClientConnection, (aerospikeError) -> {
         Stage.ConfigIssue configIssue = context.createConfigIssue("AEROSPIKE", aerospikeError.configurationName, aerospikeError.errorCode, new Object[]{aerospikeError.detailedErrorMessage});
         configIssues.add(configIssue);
      });
      return configIssues;
   }
}
