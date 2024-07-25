package com.streamsets.pipeline.stage.metadata.gen2;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.AzureUtils;
import com.streamsets.pipeline.stage.conf.DataLakeConnectionProtocol;
import com.streamsets.pipeline.stage.conf.connection.ADLSGen2Connection;
import com.streamsets.pipeline.stage.conf.connection.ADLSGen2Properties;
import com.streamsets.pipeline.stage.destination.datalake.Errors;
import com.streamsets.pipeline.stage.destination.datalake.Groups;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DataLakeGen2MetadataConfig {
   private static final Logger LOG = LoggerFactory.getLogger(DataLakeGen2MetadataConfig.class);
   private static final String ADLS_CONFIG_BEAN_PREFIX = "dataLakeConfig.";
   private static final String ADLS_CONFIG_ACCOUNT_FQDN = "dataLakeConfig.accountFQDN";
   private static final String ADLS_CONFIG_STORAGE_CONTAINER = "dataLakeConfig.storageContainer";
   private static final String ADLS_CONFIG_CLIENT_ID = "dataLakeConfig.clientId";
   private static final String ADLS_CONFIG_OAUTH_CLIENT_CREDS_TOKEN_PROVIDER_VALUE = "org.apache.hadoop.fs.azurebfs.oauth2.ClientCredsTokenProvider";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_ADLS_GEN2",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "#0",
      displayPosition = -500
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public ADLSGen2Connection connection;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Advanced Configuration",
      description = "Additional HDFS properties to pass to the underlying file system. These properties take precedence over those defined in HDFS configuration files.",
      displayPosition = 80,
      displayMode = DisplayMode.ADVANCED,
      group = "DATALAKE"
   )
   @ListBeanModel
   public List advancedConfiguration;

   private String resolveCredentialValue(Stage.Context context, CredentialValue credentialValue, String configName, List issues) {
      try {
         return credentialValue.get();
      } catch (StageException var6) {
         LOG.error(Errors.ADLS_15.getMessage(), var6.toString(), var6);
         issues.add(context.createConfigIssue(Groups.DATALAKE.name(), configName, Errors.ADLS_15, new Object[]{var6.toString()}));
         return null;
      }
   }

   private String buildAbfsUri(String container, String accountFQDN) {
      String abfsProtocol = this.connection.secureConnection ? DataLakeConnectionProtocol.ABFS_PROTOCOL_SECURE.getProtocol() : DataLakeConnectionProtocol.ABFS_PROTOCOL.getProtocol();
      return abfsProtocol + container + "@" + accountFQDN;
   }

   public String getAbfsUri(Stage.Context context, List issues) {
      String storageContainerString = this.resolveCredentialValue(context, this.connection.storageContainer, "dataLakeConfig.storageContainer", issues);
      String accountFQDNString = this.resolveCredentialValue(context, this.connection.accountFQDN, "dataLakeConfig.accountFQDN", issues);
      return this.buildAbfsUri(storageContainerString, accountFQDNString);
   }

   public Map getHdfsConfigBeans(Stage.Context context, List issues) {
      Map hdfsConfigs = new HashMap();
      String accountFQDNString = this.resolveCredentialValue(context, this.connection.accountFQDN, "dataLakeConfig.accountFQDN", issues);
      String tenantIdString = this.resolveCredentialValue(context, this.connection.tenantId, "Tenant ID", issues);
      String clientIdString = this.resolveCredentialValue(context, this.connection.clientId, "Application ID", issues);
      switch (this.connection.authMethod) {
         case CLIENT:
            hdfsConfigs.put("fs.azure.account.auth.type", "OAuth");
            hdfsConfigs.put("fs.azure.account.oauth.provider.type", "org.apache.hadoop.fs.azurebfs.oauth2.ClientCredsTokenProvider");
            hdfsConfigs.put("fs.azure.account.oauth2.client.endpoint", String.format(ADLSGen2Properties.AUTH_TOKEN_URL, tenantIdString));
            hdfsConfigs.put("fs.azure.account.oauth2.client.id", this.resolveCredentialValue(context, this.connection.clientId, "dataLakeConfig.clientId", issues));
            hdfsConfigs.put("fs.azure.account.oauth2.client.secret", this.resolveCredentialValue(context, this.connection.clientKey, "fs.azure.account.oauth2.client.secret", issues));
            break;
         case AMI:
            hdfsConfigs.put("fs.azure.account.auth.type", "OAuth");
            hdfsConfigs.put("fs.azure.account.oauth.provider.type", this.connection.authMethod.getOAuthTypeClass());
            hdfsConfigs.put("fs.azure.account.oauth2.msi.endpoint", "http://169.254.169.254/metadata/identity/oauth2/token");
            if (!clientIdString.isEmpty()) {
               hdfsConfigs.put("fs.azure.account.oauth2.client.id", clientIdString);
            }
            break;
         case SHARED_KEY:
            hdfsConfigs.put(String.format("fs.azure.account.key.%s", accountFQDNString), this.resolveCredentialValue(context, this.connection.accountKey, String.format("fs.azure.account.key.%s", accountFQDNString), issues));
      }

      hdfsConfigs.put("fs.azure.user.agent.prefix", AzureUtils.buildUserAgentString(context));
      return hdfsConfigs;
   }
}
