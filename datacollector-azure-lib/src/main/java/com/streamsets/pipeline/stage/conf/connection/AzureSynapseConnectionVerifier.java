package com.streamsets.pipeline.stage.conf.connection;

import com.google.common.annotations.VisibleForTesting;
import com.microsoft.sqlserver.jdbc.SQLServerDataSource;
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
import com.streamsets.pipeline.stage.common.synapse.AzureSynapseAuthMethod;
import com.streamsets.pipeline.stage.common.synapse.AzureSynapseConnection;
import com.streamsets.pipeline.stage.common.synapse.AzureSynapseConnectionGroups;
import com.streamsets.pipeline.stage.conf.Errors;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@StageDef(
   version = 1,
   label = "Azure Synapse Connection Verifier",
   description = "Verifies connections for Azure Synapse",
   upgraderDef = "upgrader/AzureSynapseConnectionVerifier.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(AzureSynapseConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_AZURE_SYNAPSE",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class AzureSynapseConnectionVerifier extends ConnectionVerifier {
   private static final String SQL_PASSWORD = "SqlPassword";
   private static final String ACTIVE_DIRECTORY_PASSWORD = "ActiveDirectoryPassword";
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_AZURE_SYNAPSE",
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
   public AzureSynapseConnection connection;

   @VisibleForTesting
   protected void initSqlServerDataSource(SQLServerDataSource sqlServerDataSource) {
      sqlServerDataSource.setServerName(this.connection.synapseName.get().concat(this.connection.instanceType.getValue()));
      if (AzureSynapseAuthMethod.SQL_SERVER_LOGIN.equals(this.connection.authMethod)) {
         sqlServerDataSource.setUser(this.connection.databaseUser.get());
         sqlServerDataSource.setPassword(this.connection.databasePassword.get());
         sqlServerDataSource.setAuthentication("SqlPassword");
      } else if (AzureSynapseAuthMethod.AZURE_ACTIVE_DIRECTORY.equals(this.connection.authMethod)) {
         sqlServerDataSource.setUser(this.connection.activeDirectoryId.get());
         sqlServerDataSource.setPassword(this.connection.activeDirectoryPassword.get());
         sqlServerDataSource.setAuthentication("ActiveDirectoryPassword");
      }

   }

   protected List initConnection() {
      List issues = new ArrayList();
      SQLServerDataSource sqlServerDataSource = new SQLServerDataSource();
      this.initSqlServerDataSource(sqlServerDataSource);
      if (issues.isEmpty()) {
         try {
            sqlServerDataSource.getConnection();
         } catch (SQLException var4) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue("SYNAPSE", "connection", Errors.SYANPSE_00, new Object[]{var4.getLocalizedMessage()}));
         }
      }

      return issues;
   }
}
