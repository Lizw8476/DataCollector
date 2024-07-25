package com.streamsets.pipeline.lib.jdbc.connection;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionVerifierDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.lib.jdbc.connection.common.JdbcConnectionGroups;
import com.streamsets.pipeline.lib.jdbc.multithread.DatabaseVendor;

@StageDef(
   version = 1,
   label = "Oracle Connection Verifier",
   description = "Verifies connections for Oracle",
   upgraderDef = "upgrader/OracleConnectionVerifierUpgrader.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(JdbcConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_ORACLE",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class OracleConnectionVerifier extends AbstractConnectionVerifier {
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_ORACLE",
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
   public OracleConnection connection;

   protected OracleConnection getConnection() {
      return this.connection;
   }

   protected String getType() {
      return "STREAMSETS_ORACLE";
   }

   protected DatabaseVendor getDatabaseVendor() {
      return DatabaseVendor.ORACLE;
   }
}
