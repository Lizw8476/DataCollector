package com.streamsets.pipeline.stage.common.synapse;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.api.credential.CredentialValue;

@LimitedPrivate
@Unstable
@ConnectionDef(
   label = "Azure Synapse",
   type = "STREAMSETS_AZURE_SYNAPSE",
   description = "Connects to Azure Synapse",
   version = 1,
   upgraderDef = "upgrader/AzureSynapseConnection.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR}
)
@ConfigGroups(AzureSynapseConnectionGroups.class)
public class AzureSynapseConnection {
   public static final String TYPE = "STREAMSETS_AZURE_SYNAPSE";
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Azure Synapse Name",
      description = "Name of the Azure Synapse server, for example: my-sql-dwh",
      displayPosition = 10,
      group = "#0"
   )
   public CredentialValue synapseName = () -> {
      return "";
   };
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Azure Synapse Instance Type",
      description = "Azure Synapse instance type",
      defaultValue = "DATABASE_WINDOWS_NET",
      displayPosition = 11,
      group = "#0"
   )
   @ValueChooserModel(AzureSynapseInstanceTypeChooserValues.class)
   public AzureSynapseInstanceType instanceType;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Azure Synapse Authentication",
      description = "Method used to authenticate connections to Azure Synapse",
      defaultValue = "SQL_SERVER_LOGIN",
      displayPosition = 20,
      group = "#0"
   )
   @ValueChooserModel(AzureSynapseAuthMethodChooserValues.class)
   public AzureSynapseAuthMethod authMethod;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "User",
      description = "Username for the connection to the database",
      displayPosition = 30,
      group = "#0",
      dependsOn = "authMethod",
      triggeredByValue = {"SQL_SERVER_LOGIN"}
   )
   public CredentialValue databaseUser;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Password",
      description = "Password for the connection to the database",
      displayPosition = 40,
      group = "#0",
      dependsOn = "authMethod",
      triggeredByValue = {"SQL_SERVER_LOGIN"}
   )
   public CredentialValue databasePassword;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Azure Active Directory ID",
      description = "Azure Active Directory ID for the connection to the database",
      displayPosition = 50,
      group = "#0",
      dependsOn = "authMethod",
      triggeredByValue = {"AZURE_ACTIVE_DIRECTORY"}
   )
   public CredentialValue activeDirectoryId;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Azure Active Directory Password",
      description = "Azure Active Directory password for the connection to the database",
      displayPosition = 60,
      group = "#0",
      dependsOn = "authMethod",
      triggeredByValue = {"AZURE_ACTIVE_DIRECTORY"}
   )
   public CredentialValue activeDirectoryPassword;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Azure Government Account",
      description = "Specify if the storage account used is a government account",
      displayPosition = 70,
      group = "#0"
   )
   public boolean governmentAccount;

   public AzureSynapseConnection() {
      this.instanceType = AzureSynapseInstanceType.DATABASE_WINDOWS_NET;
      this.authMethod = AzureSynapseAuthMethod.SQL_SERVER_LOGIN;
      this.databaseUser = () -> {
         return "";
      };
      this.databasePassword = () -> {
         return "";
      };
      this.activeDirectoryId = () -> {
         return "";
      };
      this.activeDirectoryPassword = () -> {
         return "";
      };
   }
}
