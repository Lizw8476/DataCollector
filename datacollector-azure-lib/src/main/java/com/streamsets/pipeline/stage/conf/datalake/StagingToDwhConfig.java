package com.streamsets.pipeline.stage.conf.datalake;

import com.azure.storage.file.datalake.models.DataLakeStorageException;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.datawarehouse.azure.accessor.AzureAccessor;
import com.streamsets.pipeline.lib.datawarehouse.azure.accessor.AzureAccessorFactory;
import com.streamsets.pipeline.lib.datawarehouse.azure.accessor.AzureCredentialConfigs;
import com.streamsets.pipeline.lib.datawarehouse.error.AzureStorageErrors;
import com.streamsets.pipeline.stage.common.synapse.AzureSynapseAuthMethod;
import com.streamsets.pipeline.stage.conf.datawarehouse.AzureDataWarehouseConfig;
import com.streamsets.pipeline.stage.conf.datawarehouse.AzureDataWarehouseGroups;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StagingToDwhConfig implements AzureCredentialConfigs {
   private static final Logger LOG = LoggerFactory.getLogger(StagingToDwhConfig.class);
   private static final String CONFIG_COPY_INTO_AUTH_METHOD = "config.dataWarehouseConfig.stagingToDwhConfig.stagingToDwhAuthMethod";
   private String accountName;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Specify Copy Statement Authentication",
      description = "Specify authentication for issuing the COPY statement. When not specified, Staging Authentication is used.",
      displayPosition = 90,
      group = "DATALAKE"
   )
   public boolean useAlternativeAuthMethod;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      defaultValue = "SAS",
      label = "Copy Statement Authentication",
      description = "Authentication method for the connection between Azure Synapse and the staging area",
      displayPosition = 95,
      group = "DATALAKE",
      dependencies = {@Dependency(
   configName = "useAlternativeAuthMethod",
   triggeredByValues = {"true"}
)}
   )
   @ValueChooserModel(StagingToDwhAuthMethodChooserValues.class)
   public StagingToDwhAuthMethod authMethod;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.CREDENTIAL,
      label = "SAS Token",
      description = "Shared access signature (SAS) token created for the file system",
      displayPosition = 100,
      group = "DATALAKE",
      dependencies = {@Dependency(
   configName = "useAlternativeAuthMethod",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "authMethod",
   triggeredByValues = {"SAS"}
)}
   )
   public CredentialValue sasToken;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.CREDENTIAL,
      defaultValue = "",
      label = "Application ID",
      description = "Azure application ID",
      displayPosition = 105,
      group = "DATALAKE",
      dependencies = {@Dependency(
   configName = "useAlternativeAuthMethod",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "authMethod",
   triggeredByValues = {"SERVICE_PRINCIPALS"}
)}
   )
   public CredentialValue clientId;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.CREDENTIAL,
      defaultValue = "",
      label = "Tenant ID",
      description = "Azure tenant ID",
      displayPosition = 110,
      group = "DATALAKE",
      dependencies = {@Dependency(
   configName = "useAlternativeAuthMethod",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "authMethod",
   triggeredByValues = {"SERVICE_PRINCIPALS"}
)}
   )
   public CredentialValue tenantId;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.CREDENTIAL,
      defaultValue = "",
      label = "Application Key",
      description = "Azure Application Key",
      displayPosition = 115,
      group = "DATALAKE",
      dependencies = {@Dependency(
   configName = "useAlternativeAuthMethod",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "authMethod",
   triggeredByValues = {"SERVICE_PRINCIPALS"}
)}
   )
   public CredentialValue clientKey;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.CREDENTIAL,
      defaultValue = "",
      label = "Storage Account Key",
      description = "Azure storage account shared key",
      displayPosition = 120,
      group = "DATALAKE",
      dependencies = {@Dependency(
   configName = "useAlternativeAuthMethod",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "authMethod",
   triggeredByValues = {"STORAGE_ACCOUNT_KEY"}
)}
   )
   public CredentialValue sharedKey;

   public boolean isUseAccountNameAndKey() {
      return this.authMethod == StagingToDwhAuthMethod.STORAGE_ACCOUNT_KEY;
   }

   public String getAccountName() {
      return this.accountName;
   }

   public CredentialValue getAccountKey() {
      return this.sharedKey;
   }

   public CredentialValue getClientId() {
      return this.clientId;
   }

   public CredentialValue getClientKey() {
      return this.clientKey;
   }

   public CredentialValue getTenantId() {
      return this.tenantId;
   }

   public boolean useAlternativeAuthMethod() {
      return this.useAlternativeAuthMethod;
   }

   public StagingToDwhAuthMethod getAuthMethod() {
      return this.authMethod;
   }

   public CredentialValue getSasToken() {
      return this.sasToken;
   }

   public List init(Target.Context context, AzureStageConfig stageConfig, AzureDataWarehouseConfig dataWarehouseConfig) {
      List issues = new ArrayList();
      if (this.useAlternativeAuthMethod && this.getAuthMethod().equals(StagingToDwhAuthMethod.AAD_USER) && !dataWarehouseConfig.getAuthMethod().equals(AzureSynapseAuthMethod.AZURE_ACTIVE_DIRECTORY)) {
         issues.add(context.createConfigIssue("DATA_WAREHOUSE_CONNECTION", "config.dataWarehouseConfig.stagingToDwhConfig.stagingToDwhAuthMethod", AzureStorageErrors.AZURE_STORAGE_17, new Object[0]));
      }

      this.accountName = stageConfig.getAccountName();
      if (this.useAlternativeAuthMethod) {
         LOG.info("Trying to connect to container {} to validate COPY INTO credentials", stageConfig.getStorageContainer());

         try {
            AzureAccessorFactory azureAccessorFactory = AzureAccessorFactory.builder().setCredentialConfigs(this).setConnectionConfigs(stageConfig).setContext(context).build();
            AzureAccessor azureAccessor = azureAccessorFactory.getAzureAccessor();
            switch (this.authMethod) {
               case SAS:
                  azureAccessor.getContainerProperties(stageConfig.getStorageContainer(), this.sasToken.get());
                  break;
               case STORAGE_ACCOUNT_KEY:
               case SERVICE_PRINCIPALS:
                  azureAccessor.getContainerProperties(stageConfig.getStorageContainer(), null);
                  break;
               case MANAGED_IDENTITY:
               case AAD_USER:
                  LOG.info("Can't validate COPY INTO authentication when configured as Managed Identity (VNet Service Endpoints) or Azure Active Directory User");
            }
         } catch (DataLakeStorageException var8) {
            LOG.error(AzureStorageErrors.AZURE_STORAGE_05.getMessage(), var8);
            int status = var8.getStatusCode();
            String errorConfig = null;
            if (status == 403) {
               errorConfig = "config.dataWarehouseConfig.stagingToDwhConfig.stagingToDwhAuthMethod";
            }

            issues.add(context.createConfigIssue(AzureDataWarehouseGroups.DATALAKE.name(), errorConfig, AzureStorageErrors.AZURE_STORAGE_05, new Object[]{status}));
         } catch (Exception var9) {
            LOG.error(AzureStorageErrors.AZURE_STORAGE_05.getMessage(), var9);
            issues.add(context.createConfigIssue("DATALAKE", null, AzureStorageErrors.AZURE_STORAGE_05, new Object[]{var9}));
         }
      }

      return issues;
   }
}
