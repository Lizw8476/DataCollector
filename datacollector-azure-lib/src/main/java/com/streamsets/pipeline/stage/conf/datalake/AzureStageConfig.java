package com.streamsets.pipeline.stage.conf.datalake;

import com.azure.storage.file.datalake.models.DataLakeStorageException;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.datawarehouse.azure.AzureStageFileWriter;
import com.streamsets.pipeline.lib.datawarehouse.azure.StageFileWriter;
import com.streamsets.pipeline.lib.datawarehouse.azure.accessor.AzureAccessor;
import com.streamsets.pipeline.lib.datawarehouse.azure.accessor.AzureAccessorFactory;
import com.streamsets.pipeline.lib.datawarehouse.azure.accessor.AzureConnectionConfigs;
import com.streamsets.pipeline.lib.datawarehouse.azure.accessor.AzureCredentialConfigs;
import com.streamsets.pipeline.lib.datawarehouse.error.AzureStorageErrors;
import com.streamsets.pipeline.lib.el.ELUtils;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.stage.conf.datawarehouse.AzureDataWarehouseConfig;
import com.streamsets.pipeline.stage.conf.datawarehouse.AzureDataWarehouseGroups;
import com.streamsets.pipeline.stage.conf.datawarehouse.DataConfigs;
import com.streamsets.pipeline.stage.conf.datawarehouse.StageConfig;
import com.streamsets.pipeline.stage.conf.datawarehouse.StageConfigs;
import java.net.UnknownHostException;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.TimeZone;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AzureStageConfig extends StageConfig implements AzureCredentialConfigs, AzureConnectionConfigs {
   private static final Logger LOG = LoggerFactory.getLogger(AzureStageConfig.class);
   private static final String CONFIG_PREFIX = "config.azureStage.";
   private static final Pattern EL_PATTERN = Pattern.compile(".*(\\$\\{.+}.*)+");
   private Target.Context context;
   private AzureStageConfigContext azureStageConfigContext;
   private ELEval dirPathTemplateEval;
   private ELVars dirPathTemplateVars;
   private Calendar calendar;
   private boolean isDirPathEL = false;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.MODEL,
      defaultValue = "ADLSG2",
      label = "Storage Type",
      description = "Type of the storage account used for staging",
      displayPosition = 10,
      group = "DATALAKE"
   )
   @ValueChooserModel(AzureStorageTypeChooserValues.class)
   public AzureStorageType storageType;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      defaultValue = "<storage-account-name>",
      label = "Account Name",
      description = "Name of the storage account",
      displayPosition = 20,
      group = "DATALAKE"
   )
   public String accountName;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Azure Government Account",
      description = "Specify if the storage account used is a government account",
      displayPosition = 25,
      group = "DATALAKE"
   )
   public boolean governmentAccount;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      defaultValue = "<container-name>",
      label = "Container Name",
      description = "File system or container to stage the data",
      displayPosition = 30,
      group = "DATALAKE"
   )
   public String storageContainer;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.MODEL,
      defaultValue = "OAUTH",
      label = "Staging Authentication",
      description = "Method to authenticate the connection to the staging area",
      displayPosition = 40,
      group = "DATALAKE"
   )
   @ValueChooserModel(AuthMethodGen2ChooserValues.class)
   public AuthMethodGen2 adlsAuthMethod;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.CREDENTIAL,
      defaultValue = "",
      label = "Application ID",
      description = "Azure application ID",
      displayPosition = 50,
      group = "DATALAKE",
      dependsOn = "adlsAuthMethod",
      triggeredByValue = {"OAUTH"}
   )
   public CredentialValue clientId;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.CREDENTIAL,
      defaultValue = "",
      label = "Tenant ID",
      description = "Azure tenant ID",
      displayPosition = 60,
      group = "DATALAKE",
      dependsOn = "adlsAuthMethod",
      triggeredByValue = {"OAUTH"}
   )
   public CredentialValue tenantId;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.CREDENTIAL,
      defaultValue = "",
      label = "Application Key",
      description = "Azure application key",
      displayPosition = 70,
      group = "DATALAKE",
      dependsOn = "adlsAuthMethod",
      triggeredByValue = {"OAUTH"}
   )
   public CredentialValue clientKey;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.CREDENTIAL,
      defaultValue = "",
      label = "Storage Account Key",
      description = "Azure storage account shared key",
      displayPosition = 80,
      group = "DATALAKE",
      dependsOn = "adlsAuthMethod",
      triggeredByValue = {"SHARED_KEY"}
   )
   public CredentialValue accountKey;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      elDefs = {TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      defaultValue = "tmp/out/${YYYY()}-${MM()}-${DD()}-${hh()}",
      label = "Directory Template",
      displayPosition = 200,
      group = "DATALAKE"
   )
   public String dirPathTemplate;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      defaultValue = "UTC",
      label = "Data Time Zone",
      description = "Time zone to use to resolve the date time of a time-based partition prefix",
      displayPosition = 210,
      group = "DATALAKE"
   )
   @ValueChooserModel(com.streamsets.pipeline.config.TimeZoneChooserValues.class)
   public String timeZoneID;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      label = "Stage File Prefix",
      type = Type.STRING,
      defaultValue = "streamsets",
      description = "Prefix to use for the name of the staged files",
      displayPosition = 220,
      group = "DATALAKE"
   )
   public String filePrefix;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      defaultValue = "true",
      type = Type.BOOLEAN,
      label = "Purge Stage File After Loading",
      description = "Purges a staged file after its data is successfully loaded to Azure Synapse",
      displayPosition = 230,
      group = "DATALAKE"
   )
   public boolean purgeDataFile;

   public String getAzureContainer() throws StageException {
      return this.storageContainer;
   }

   public String getAzureBlobPrefix() {
      return this.filePrefix;
   }

   public String getFilePrefix() {
      return this.filePrefix;
   }

   public String getFilePath() {
      String template = this.dirPathTemplate.startsWith("/") ? this.dirPathTemplate.substring(1) : this.dirPathTemplate;
      return this.isDirPathEL ? (String)this.dirPathTemplateEval.eval(this.dirPathTemplateVars, template, String.class) : this.dirPathTemplate;
   }

   public boolean isUseAccountNameAndKey() {
      return AuthMethodGen2.SHARED_KEY.equals(this.adlsAuthMethod);
   }

   public String getAccountName() {
      return this.accountName;
   }

   public CredentialValue getAccountKey() {
      return this.accountKey;
   }

   public String getAzureServiceUrl() throws StageException {
      String storage = this.storageType == AzureStorageType.ADLSG2 ? "dfs" : "blob";
      String domain = this.governmentAccount ? "usgovcloudapi" : "windows";
      return String.format("https://%s.%s.core.%s.net", this.accountName, storage, domain);
   }

   public AzureStorageType getStorageType() {
      return this.storageType;
   }

   public StageFileWriter getStageWriter(DataConfigs dataConfigs, StageConfigs stageConfigs) {
      return new AzureStageFileWriter(dataConfigs, stageConfigs, this.azureStageConfigContext.getAzureAccessor());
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

   public boolean isPurgeDataFile() {
      return this.purgeDataFile;
   }

   public String getStorageContainer() {
      return this.storageContainer;
   }

   public boolean isGovernmentAccount() {
      return this.governmentAccount;
   }

   public void setGovernmentAccount(boolean governmentAccount) {
      this.governmentAccount = governmentAccount;
   }

   public List init(Target.Context context, AzureDataWarehouseConfig azureDataWarehouseConfig) {
      this.context = context;
      List issues = new ArrayList();
      this.dirPathTemplateEval = context.createELEval("dirPathTemplate");
      this.dirPathTemplateVars = context.createELVars();
      this.calendar = Calendar.getInstance(TimeZone.getTimeZone(ZoneId.of(this.timeZoneID)));
      if (EL_PATTERN.matcher(this.dirPathTemplate).matches()) {
         this.isDirPathEL = true;
         TimeEL.setCalendarInContext(this.dirPathTemplateVars, this.calendar);
         TimeNowEL.setTimeNowInContext(this.dirPathTemplateVars, new Date());
         ELUtils.validateExpression(this.dirPathTemplate, context, "DATALAKE", "config.azureStage.dirPathTemplate", AzureStorageErrors.AZURE_STORAGE_18, issues);
      }

      if (context.getRunnerId() == 0) {
         AzureStageConfigContext.Builder azureStageConfigContextBuilder = AzureStageConfigContext.builder();
         azureStageConfigContextBuilder.setContainer(this.storageContainer);
         AzureAccessorFactory azureAccessorFactory = AzureAccessorFactory.builder().setCredentialConfigs(this).setConnectionConfigs(this).setContext(context).build();
         AzureAccessor azureAccessor = azureAccessorFactory.getAzureAccessor();

         try {
            azureAccessor.getContainerProperties(this.storageContainer, null);
            azureStageConfigContextBuilder.setAzureAccessor(azureAccessor);
         } catch (DataLakeStorageException var10) {
            LOG.error(AzureStorageErrors.AZURE_STORAGE_05.getMessage(), var10);
            int status = var10.getStatusCode();
            String errorConfig = null;
            if (status == 404) {
               errorConfig = "config.azureStage.storageContainer";
            } else if (status == 403) {
               errorConfig = "config.azureStage.adlsAuthMethod";
            }

            issues.add(context.createConfigIssue("DATALAKE", errorConfig, AzureStorageErrors.AZURE_STORAGE_05, new Object[]{status}));
         } catch (Exception var11) {
            if (var11.getCause() != null && var11.getCause() instanceof UnknownHostException) {
               LOG.error(AzureStorageErrors.AZURE_STORAGE_09.getMessage(), this.accountName, var11);
               issues.add(context.createConfigIssue("DATALAKE", "config.azureStage.accountName", AzureStorageErrors.AZURE_STORAGE_09, new Object[]{this.accountName, var11}));
            } else {
               LOG.error(AzureStorageErrors.AZURE_STORAGE_05.getMessage(), var11);
               issues.add(context.createConfigIssue("DATALAKE", null, AzureStorageErrors.AZURE_STORAGE_05, new Object[]{var11}));
            }
         }

         if (this.filePrefix.startsWith("/")) {
            LOG.error(AzureStorageErrors.AZURE_STORAGE_06.getMessage());
            issues.add(context.createConfigIssue("DATALAKE", "config.azureStage.filePrefix", AzureStorageErrors.AZURE_STORAGE_06, new Object[0]));
         }

         if (issues.isEmpty()) {
            this.azureStageConfigContext = azureStageConfigContextBuilder.build();
            context.getStageRunnerSharedMap().put(AzureStageConfigContext.class.getName(), this.azureStageConfigContext);
         }
      } else {
         this.azureStageConfigContext = (AzureStageConfigContext)context.getStageRunnerSharedMap().get(AzureStageConfigContext.class.getName());
         if (this.azureStageConfigContext == null) {
            LOG.error(AzureStorageErrors.AZURE_STORAGE_08.getMessage(), "Azure Stage Configuration Context");
            issues.add(context.createConfigIssue(AzureDataWarehouseGroups.DATALAKE.name(), null, AzureStorageErrors.AZURE_STORAGE_08, new Object[]{"Azure Stage Configuration Context"}));
         }
      }

      return issues;
   }

   public void destroy() {
   }
}
