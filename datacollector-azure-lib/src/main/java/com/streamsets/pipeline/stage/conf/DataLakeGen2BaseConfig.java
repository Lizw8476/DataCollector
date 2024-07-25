package com.streamsets.pipeline.stage.conf;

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
import com.streamsets.pipeline.lib.hdfs.common.HdfsBaseConfigBean;
import com.streamsets.pipeline.stage.conf.connection.ADLSGen2Connection;
import com.streamsets.pipeline.stage.conf.connection.ADLSGen2Properties;
import com.streamsets.pipeline.stage.conf.connection.EndpointType;
import com.streamsets.pipeline.stage.destination.datalake.gen2.DataLakeGen2TargetGroups;
import com.streamsets.pipeline.stage.destination.hdfs.HadoopConfigBean;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DataLakeGen2BaseConfig {
   private static final Logger LOG = LoggerFactory.getLogger(DataLakeGen2BaseConfig.class);
   private static final String ADLS_CONFIG_BEAN_PREFIX = "dataLakeConfig.";
   private static final String ADLS_CONFIG_ACCOUNT_FQDN = "dataLakeConfig.accountFQDN";
   private static final String ADLS_CONFIG_STORAGE_CONTAINER = "dataLakeConfig.storageContainer";
   private static final String ADLS_CONFIG_OAUTH_CLIENT_CREDS_TOKEN_PROVIDER_VALUE = "org.apache.hadoop.fs.azurebfs.oauth2.ClientCredsTokenProvider";
   private static final String ADLS_USER_AGENT_STRING_KEY = "fs.azure.user.agent.prefix";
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

   public void init(HdfsBaseConfigBean hdfsBaseConfigBean, Stage.Context context, List issues) {
      this.initHiddenDefaults(hdfsBaseConfigBean);
      String clientIdString = this.resolveCredentialValue(context, this.connection.clientId, "Application ID", issues);
      String tenantIdString = this.resolveCredentialValue(context, this.connection.tenantId, "Tenant ID", issues);
      String storageContainerString = this.resolveCredentialValue(context, this.connection.storageContainer, "dataLakeConfig.storageContainer", issues);
      String accountFQDNString = this.resolveCredentialValue(context, this.connection.accountFQDN, "dataLakeConfig.accountFQDN", issues);
      hdfsBaseConfigBean.hdfsUri = this.buildAbfsUri(storageContainerString, accountFQDNString);
      switch (this.connection.authMethod) {
         case CLIENT:
            if (clientIdString.isEmpty()) {
               issues.add(context.createConfigIssue(DataLakeGen2TargetGroups.DATALAKE.name(), "Application ID", com.streamsets.pipeline.stage.destination.datalake.Errors.ADLS_16, new Object[]{"Application ID"}));
            }

            hdfsBaseConfigBean.hdfsConfigs.add(new HadoopConfigBean("fs.azure.account.auth.type", "OAuth"));
            hdfsBaseConfigBean.hdfsConfigs.add(new HadoopConfigBean("fs.azure.account.oauth.provider.type", "org.apache.hadoop.fs.azurebfs.oauth2.ClientCredsTokenProvider"));
            hdfsBaseConfigBean.hdfsConfigs.add(new HadoopConfigBean("fs.azure.account.oauth2.client.endpoint", this.connection.endpointType == EndpointType.URL ? this.connection.endpointURL : String.format(ADLSGen2Properties.AUTH_TOKEN_URL, tenantIdString)));
            hdfsBaseConfigBean.hdfsConfigs.add(new HadoopConfigBean("fs.azure.account.oauth2.client.id", clientIdString));
            hdfsBaseConfigBean.hdfsConfigs.add(new HadoopConfigBean("fs.azure.account.oauth2.client.secret", this.connection.clientKey));
            break;
         case AMI:
            hdfsBaseConfigBean.hdfsConfigs.add(new HadoopConfigBean("fs.azure.account.auth.type", "OAuth"));
            hdfsBaseConfigBean.hdfsConfigs.add(new HadoopConfigBean("fs.azure.account.oauth.provider.type", this.connection.authMethod.getOAuthTypeClass()));
            hdfsBaseConfigBean.hdfsConfigs.add(new HadoopConfigBean("fs.azure.account.oauth2.msi.endpoint", "http://169.254.169.254/metadata/identity/oauth2/token"));
            if (!clientIdString.isEmpty()) {
               hdfsBaseConfigBean.hdfsConfigs.add(new HadoopConfigBean("fs.azure.account.oauth2.client.id", clientIdString));
            }
            break;
         case SHARED_KEY:
            hdfsBaseConfigBean.hdfsConfigs.add(new HadoopConfigBean(String.format("fs.azure.account.key.%s", accountFQDNString), this.connection.accountKey));
      }

      hdfsBaseConfigBean.hdfsConfigs.addAll(this.advancedConfiguration);
      hdfsBaseConfigBean.hdfsConfigs.add(new HadoopConfigBean("fs.azure.user.agent.prefix", AzureUtils.buildUserAgentString(context)));
   }

   private String resolveCredentialValue(Stage.Context context, CredentialValue credentialValue, String configName, List issues) {
      try {
         return credentialValue.get();
      } catch (StageException var6) {
         LOG.error(com.streamsets.pipeline.stage.destination.datalake.Errors.ADLS_15.getMessage(), var6.toString(), var6);
         issues.add(context.createConfigIssue(DataLakeGen2TargetGroups.DATALAKE.name(), configName, com.streamsets.pipeline.stage.destination.datalake.Errors.ADLS_15, new Object[]{var6.toString()}));
         return null;
      }
   }

   private void initHiddenDefaults(HdfsBaseConfigBean hdfsBaseConfigBean) {
      hdfsBaseConfigBean.hdfsUser = "";
      hdfsBaseConfigBean.hdfsKerberos = false;
      hdfsBaseConfigBean.hdfsConfDir = "";
      hdfsBaseConfigBean.hdfsConfigs = new ArrayList();
   }

   private String buildAbfsUri(String container, String accountFQDN) {
      String abfsProtocol = this.connection.secureConnection ? DataLakeConnectionProtocol.ABFS_PROTOCOL_SECURE.getProtocol() : DataLakeConnectionProtocol.ABFS_PROTOCOL.getProtocol();
      return abfsProtocol + container + "@" + accountFQDN;
   }
}
