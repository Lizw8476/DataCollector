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
   label = "Postgres Connection Verifier",
   description = "Verifies connections for Postgres",
   upgraderDef = "upgrader/PostgresConnectionVerifierUpgrader.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(JdbcConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_POSTGRES",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class PostgresConnectionVerifier extends AbstractConnectionVerifier {
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_POSTGRES",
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
   public PostgresConnection connection;

   protected PostgresConnection getConnection() {
      return this.connection;
   }

   protected String getType() {
      return "STREAMSETS_POSTGRES";
   }

   protected DatabaseVendor getDatabaseVendor() {
      return DatabaseVendor.STREAMSETS_POSTGRESQL_PROXY;
   }
}
