package com.streamsets.pipeline.lib.datawarehouse.sql.copy;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.datawarehouse.sql.SqlIngestGenerator;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.TableDef;
import com.streamsets.pipeline.stage.conf.datalake.AzureStageConfig;
import com.streamsets.pipeline.stage.conf.datalake.AzureStorageType;
import com.streamsets.pipeline.stage.conf.datalake.StagingToDwhAuthMethod;
import com.streamsets.pipeline.stage.conf.datalake.StagingToDwhConfig;

public class CopyIntoGenerator extends SqlIngestGenerator {
   private final AzureStageConfig azureStageConfig;
   private final StagingToDwhConfig stagingToDwhConfig;
   private static final String OAUTH_TOKEN_ENDPOINT_TEMPLATE = "https://login.microsoftonline.com/%s/oauth2/token";

   public static Builder builder() {
      return new Builder();
   }

   public CopyIntoGenerator(AzureStageConfig azureStageConfig, StagingToDwhConfig stagingToDwhConfig) {
      this.azureStageConfig = azureStageConfig;
      this.stagingToDwhConfig = stagingToDwhConfig;
   }

   public String createSqlTemplate(TableDef tableDef, String stagedFile) throws StageException {
      String credential = "";
      String identity = "";
      String secret = "";
      String pathFormat;
      if (!this.stagingToDwhConfig.useAlternativeAuthMethod()) {
         if (this.azureStageConfig.isUseAccountNameAndKey()) {
            identity = "Storage Account Key";
            secret = String.format(", SECRET='%s'", this.azureStageConfig.getAccountKey().get());
         } else {
            pathFormat = String.format("https://login.microsoftonline.com/%s/oauth2/token", this.azureStageConfig.getTenantId().get());
            identity = String.format("%s@%s", this.azureStageConfig.getClientId().get(), pathFormat);
            secret = String.format(", SECRET='%s'", this.azureStageConfig.getClientKey().get());
         }
      } else {
         switch (this.stagingToDwhConfig.getAuthMethod()) {
            case SAS:
               identity = "Shared Access Signature";
               secret = String.format(", SECRET='%s'", this.stagingToDwhConfig.getSasToken().get());
               break;
            case SERVICE_PRINCIPALS:
               identity = String.format("%s@%s", this.stagingToDwhConfig.getClientId().get(), this.getOauthTokenEndpoint(this.stagingToDwhConfig.getTenantId().get()));
               secret = String.format(", SECRET='%s'", this.stagingToDwhConfig.getClientKey().get());
               break;
            case STORAGE_ACCOUNT_KEY:
               identity = "Storage Account Key";
               secret = String.format(", SECRET='%s'", this.stagingToDwhConfig.getAccountKey().get());
               break;
            case MANAGED_IDENTITY:
               identity = "Managed Identity";
            case AAD_USER:
         }
      }

      if (this.stagingToDwhConfig.getAuthMethod() != StagingToDwhAuthMethod.AAD_USER) {
         credential = String.format(", CREDENTIAL=(IDENTITY='%s'%s)", identity, secret);
      }

      pathFormat = stagedFile.startsWith("/") ? "%s%s" : "%s/%s";
      return String.format("COPY INTO %s FROM '%s' WITH ( FILE_TYPE = 'CSV', FIELDQUOTE = '''', FIELDTERMINATOR = ',', ROWTERMINATOR='0X0A'%s)", tableDef.getFullTableName(), String.format(pathFormat, this.getStorageBasePath(), stagedFile), credential);
   }

   private String getStorageBasePath() throws StageException {
      String type = this.azureStageConfig.getStorageType() == AzureStorageType.ADLSG2 ? "dfs" : "blob";
      String domain = this.azureStageConfig.isGovernmentAccount() ? "usgovcloudapi" : "windows";
      return String.format("https://%s.%s.core.%s.net/%s", this.azureStageConfig.getAccountName(), type, domain, this.azureStageConfig.getAzureContainer());
   }

   private String getOauthTokenEndpoint(String tenantId) {
      return String.format("https://login.microsoftonline.com/%s/oauth2/token", tenantId);
   }

   public static class Builder {
      private AzureStageConfig azureStageConfig;
      private StagingToDwhConfig stagingToDwhConfig;

      public Builder setAzureStageConfig(AzureStageConfig azureStageConfig) {
         this.azureStageConfig = azureStageConfig;
         return this;
      }

      public Builder setStagingToDwhConfig(StagingToDwhConfig stagingToDwhConfig) {
         this.stagingToDwhConfig = stagingToDwhConfig;
         return this;
      }

      public CopyIntoGenerator build() {
         Preconditions.checkNotNull(this.azureStageConfig, "azureStageConfig cannot be NULL");
         Preconditions.checkNotNull(this.stagingToDwhConfig, "stagingToDwhConfig cannot be NULL");
         return new CopyIntoGenerator(this.azureStageConfig, this.stagingToDwhConfig);
      }
   }
}
