package com.streamsets.pipeline.stage.origin.datalake.gen1;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.AzureUtils;
import com.streamsets.pipeline.stage.conf.DataLakeConnectionProtocol;
import com.streamsets.pipeline.stage.conf.DataLakeSourceGroups;
import com.streamsets.pipeline.stage.destination.datalake.Errors;
import com.streamsets.pipeline.stage.destination.hdfs.HadoopConfigBean;
import com.streamsets.pipeline.stage.origin.hdfs.HdfsSourceConfigBean;
import java.net.URI;
import java.security.PrivilegedExceptionAction;
import java.util.ArrayList;
import java.util.List;
import org.apache.hadoop.fs.FileSystem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DataLakeSourceConfig extends HdfsSourceConfigBean {
   private static final Logger LOG = LoggerFactory.getLogger(DataLakeSourceConfig.class);
   private static final String ADLS_CONFIG_BEAN_PREFIX = "dataLakeConfig.";
   private static final String ADLS_CONFIG_ACCOUNT_FQDN = "dataLakeConfig.accountFQDN";
   private static final String ADLS_CONFIG_AUTH_TOKEN_ENDPOINT = "dataLakeConfig.authTokenEndpoint";
   private static final String ADLS_CONFIG_CLIENT_ID = "dataLakeConfig.clientId";
   private static final String ADLS_CONFIG_CLIENT_KEY = "dataLakeConfig.clientKey";
   private static final String ADLS_USER_AGENT_STRING_KEY = "fs.azure.user.agent.prefix";
   private static final String ADLS_GEN1_ACCESS_TOKEN_PROVIDER_KEY = "dfs.adls.oauth2.access.token.provider.type";
   private static final String ADLS_GEN1_ACCESS_TOKEN_PROVIDER_VALUE = "ClientCredential";
   private static final String ADLS_GEN1_REFRESH_URL_KEY = "dfs.adls.oauth2.refresh.url";
   private static final String ADLS_GEN1_CLIENT_ID_KEY = "dfs.adls.oauth2.client.id";
   private static final String ADLS_GEN1_CLIENT_SECRET_KEY = "dfs.adls.oauth2.credential";
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      defaultValue = "",
      label = "Application ID",
      description = "Azure application ID",
      displayPosition = 10,
      group = "DATALAKE"
   )
   public CredentialValue clientId;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      defaultValue = "https://login.microsoftonline.com/example-example",
      label = "Auth Token Endpoint",
      description = "Azure auth token endpoint",
      displayPosition = 20,
      group = "DATALAKE"
   )
   public CredentialValue authTokenEndpoint;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      defaultValue = "example.azuredatalakestore.net",
      label = "Account FQDN",
      description = "The fully qualified domain name of the Data Lake Storage account",
      displayPosition = 30,
      group = "DATALAKE"
   )
   public CredentialValue accountFQDN;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      defaultValue = "",
      label = "Application Key",
      description = "Azure application key",
      displayPosition = 40,
      group = "DATALAKE"
   )
   public CredentialValue clientKey;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Advanced Configuration",
      description = "Additional HDFS properties to pass to the underlying file system. These properties take precedence over those defined in HDFS configuration files.",
      displayPosition = 60,
      displayMode = DisplayMode.ADVANCED,
      group = "DATALAKE"
   )
   @ListBeanModel
   public List advancedConfiguration;

   public void init(Stage.Context context, List issues) {
      this.initHiddenDefaults();
      String accountFQDNString = this.resolveCredentialValue(context, this.accountFQDN, "dataLakeConfig.accountFQDN", issues);
      this.hdfsUri = this.buildAdlUri(accountFQDNString);
      String authEndPoint = this.resolveCredentialValue(context, this.authTokenEndpoint, "dataLakeConfig.authTokenEndpoint", issues);
      String clientIdString = this.resolveCredentialValue(context, this.clientId, "dataLakeConfig.clientId", issues);
      String clientKeyString = this.resolveCredentialValue(context, this.clientKey, "dataLakeConfig.clientKey", issues);
      this.hdfsConfigs.add(new HadoopConfigBean("dfs.adls.oauth2.access.token.provider.type", "ClientCredential"));
      this.hdfsConfigs.add(new HadoopConfigBean("dfs.adls.oauth2.refresh.url", authEndPoint));
      this.hdfsConfigs.add(new HadoopConfigBean("dfs.adls.oauth2.client.id", clientIdString));
      this.hdfsConfigs.add(new HadoopConfigBean("dfs.adls.oauth2.credential", clientKeyString));
      this.hdfsConfigs.addAll(this.advancedConfiguration);
      this.hdfsConfigs.add(new HadoopConfigBean("fs.azure.user.agent.prefix", AzureUtils.buildUserAgentString(context)));
      super.init(context, issues);
   }

   private String resolveCredentialValue(Stage.Context context, CredentialValue credentialValue, String configName, List issues) {
      try {
         return credentialValue.get();
      } catch (StageException var6) {
         LOG.error(Errors.ADLS_15.getMessage(), var6.toString(), var6);
         issues.add(context.createConfigIssue(DataLakeSourceGroups.DATALAKE.name(), configName, Errors.ADLS_15, new Object[]{var6.toString()}));
         return null;
      }
   }

   private void initHiddenDefaults() {
      this.hdfsUser = "";
      this.hdfsKerberos = false;
      this.hdfsConfDir = "";
      this.hdfsConfigs = new ArrayList();
   }

   private String buildAdlUri(String accountFQDN) {
      return DataLakeConnectionProtocol.ADL_PROTOCOL_SECURE.getProtocol() + accountFQDN;
   }

   protected FileSystem createFileSystem() throws Exception {
      try {
         return (FileSystem)this.userUgi.doAs(new PrivilegedExceptionAction() {
            public FileSystem run() throws Exception {
               return FileSystem.newInstance(new URI(DataLakeSourceConfig.this.hdfsUri), DataLakeSourceConfig.this.hdfsConfiguration);
            }
         });
      } catch (RuntimeException var3) {
         Throwable cause = var3.getCause();
         if (cause instanceof Exception) {
            throw (Exception)cause;
         } else {
            throw var3;
         }
      }
   }
}
