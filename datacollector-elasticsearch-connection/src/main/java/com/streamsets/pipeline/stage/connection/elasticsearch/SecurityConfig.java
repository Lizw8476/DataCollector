package com.streamsets.pipeline.stage.connection.elasticsearch;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.stage.lib.aws.AwsRegion;
import com.streamsets.pipeline.stage.lib.aws.AwsRegionChooserValues;

public class SecurityConfig {
   public static final String ENDPOINT_CONFIG_NAME = "endpoint";
   public static final String SECURITY_USER_CONFIG_NAME = "securityUser";
   public static final String SECURITY_PASSWORD_CONFIG_NAME = "securityPassword";
   public static final String ACCESS_KEY_ID_CONFIG_NAME = "awsAccessKeyId";
   public static final String SSL_TRUSTSTORE_PATH_CONFIG_NAME = "sslTrustStorePath";
   public static final String SSL_TRUSTSTORE_PASSWORD_CONFIG_NAME = "sslTrustStorePassword";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Mode",
      description = "Security mode to use for Elasticsearch authentication",
      dependsOn = "useSecurity^",
      triggeredByValue = {"true"},
      defaultValue = "BASIC",
      displayPosition = 37,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   @ValueChooserModel(SecurityModeChooserValues.class)
   public SecurityMode securityMode;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "Region",
      dependencies = {@Dependency(
   configName = "useSecurity^",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "securityMode",
   triggeredByValues = {"AWSSIGV4"}
)},
      displayPosition = 38,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   @ValueChooserModel(AwsRegionChooserValues.class)
   public AwsRegion awsRegion;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Endpoint",
      description = "",
      defaultValue = "",
      displayPosition = 39,
      displayMode = DisplayMode.BASIC,
      dependsOn = "awsRegion",
      triggeredByValue = {"OTHER"},
      group = "#0"
   )
   public String endpoint;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      defaultValue = "",
      label = "Access Key ID",
      dependencies = {@Dependency(
   configName = "useSecurity^",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "securityMode",
   triggeredByValues = {"AWSSIGV4"}
)},
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public CredentialValue awsAccessKeyId;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      defaultValue = "",
      label = "Secret Access Key",
      dependencies = {@Dependency(
   configName = "useSecurity^",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "securityMode",
   triggeredByValues = {"AWSSIGV4"}
)},
      displayPosition = 41,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public CredentialValue awsSecretAccessKey;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "User Name",
      description = "Elasticsearch user name",
      dependencies = {@Dependency(
   configName = "useSecurity^",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "securityMode",
   triggeredByValues = {"BASIC"}
)},
      displayPosition = 42,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public CredentialValue securityUser;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Password",
      description = "Elasticsearch password",
      dependencies = {@Dependency(
   configName = "useSecurity^",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "securityMode",
   triggeredByValues = {"BASIC"}
)},
      displayPosition = 43,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public CredentialValue securityPassword;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      label = "Enable SSL",
      defaultValue = "false",
      description = "Enables SSL usage",
      dependencies = {@Dependency(
   configName = "useSecurity^",
   triggeredByValues = {"true"}
)},
      displayPosition = 44,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public boolean enableSSL;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "SSL TrustStore Path",
      description = "",
      dependencies = {@Dependency(
   configName = "useSecurity^",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "enableSSL",
   triggeredByValues = {"true"}
)},
      triggeredByValue = {"true"},
      displayPosition = 45,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public String sslTrustStorePath;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "SSL TrustStore Password",
      dependencies = {@Dependency(
   configName = "useSecurity^",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "enableSSL",
   triggeredByValues = {"true"}
)},
      triggeredByValue = {"true"},
      displayPosition = 46,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public CredentialValue sslTrustStorePassword;

   public SecurityConfig() {
      this.securityMode = SecurityMode.BASIC;
      this.awsAccessKeyId = () -> {
         return "";
      };
      this.awsSecretAccessKey = () -> {
         return "";
      };
      this.securityUser = () -> {
         return "";
      };
      this.securityPassword = () -> {
         return "";
      };
      this.enableSSL = false;
      this.sslTrustStorePassword = () -> {
         return "";
      };
   }
}
