package com.streamsets.pipeline.lib.connection.snowflake;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.connection.snowflake.utils.ConnectionConfigurationChooser;
import com.streamsets.pipeline.lib.connection.snowflake.utils.SnowflakeLegacyUrlBuilder;
import com.streamsets.pipeline.lib.connection.snowflake.utils.SnowflakePreferredUrlBuilder;
import com.streamsets.pipeline.lib.connection.snowflake.utils.SnowflakeUrlBuilder;
import java.util.ArrayList;
import java.util.List;

@ConnectionDef(
   label = "Snowflake",
   type = "STREAMSETS_SNOWFLAKE",
   description = "Connects to Snowflake",
   version = 8,
   upgraderDef = "upgrader/SnowflakeConnectionUpgrader.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR, ConnectionEngine.TRANSFORMER}
)
@ConfigGroups(SnowflakeConnectionGroups.class)
public class SnowflakeConnection {
   public static final String TYPE = "STREAMSETS_SNOWFLAKE";
   private SnowflakeUrlBuilder urlBuilder;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      defaultValue = "false",
      type = Type.BOOLEAN,
      label = "Use Custom JDBC URL",
      description = "If set, the URL specified is used to connect to Snowflake",
      displayPosition = 10,
      group = "#0"
   )
   public boolean useCustomUrl;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      defaultValue = "true",
      label = "Include Organization",
      description = "Use the Snowflake organization name with the account to connect to Snowflake",
      type = Type.BOOLEAN,
      displayPosition = 20,
      group = "#0",
      dependencies = {@Dependency(
   configName = "useCustomUrl",
   triggeredByValues = {"false"}
)}
   )
   public boolean useSnowflakeOrganizationURL;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      label = "Use Private Link Snowflake URL",
      type = Type.BOOLEAN,
      defaultValue = "false",
      displayPosition = 210,
      group = "#0",
      dependencies = {@Dependency(
   configName = "useCustomUrl",
   triggeredByValues = {"false"}
)}
   )
   public boolean usePrivateLinkURL;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.CREDENTIAL,
      label = "Organization",
      description = "The Snowflake organization",
      displayPosition = 40,
      group = "#0",
      dependencies = {@Dependency(
   configName = "useSnowflakeOrganizationURL",
   triggeredByValues = {"true"}
)}
   )
   public CredentialValue organization;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      defaultValue = "AWS_US_WEST_2",
      type = Type.MODEL,
      label = "Snowflake Region",
      displayPosition = 50,
      group = "#0",
      dependencies = {@Dependency(
   configName = "useSnowflakeOrganizationURL",
   triggeredByValues = {"false"}
)}
   )
   @ValueChooserModel(SnowflakeRegionChooserValues.class)
   public SnowflakeRegion snowflakeRegion;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      defaultValue = "",
      type = Type.STRING,
      label = "Custom Snowflake Region",
      description = "Typical formats are \"us-east-1\" or \"east-us-2.azure\"",
      displayPosition = 60,
      group = "#0",
      dependencies = {@Dependency(
   configName = "snowflakeRegion",
   triggeredByValues = {"OTHER"}
)}
   )
   public String customSnowflakeRegion;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      defaultValue = "jdbc:snowflake://[HOST]:[PORT]",
      type = Type.CREDENTIAL,
      label = "Custom JDBC URL",
      displayPosition = 30,
      group = "#0",
      dependencies = {@Dependency(
   configName = "useCustomUrl",
   triggeredByValues = {"true"}
)}
   )
   public CredentialValue customUrl;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.CREDENTIAL,
      label = "Account",
      description = "The Snowflake account identifier available in the specified region or organization",
      displayPosition = 70,
      group = "#0",
      dependencies = {@Dependency(
   configName = "useCustomUrl",
   triggeredByValues = {"false"}
)}
   )
   public CredentialValue account;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      defaultValue = "CREDENTIALS",
      type = Type.MODEL,
      label = "Authentication Method",
      displayPosition = 80,
      group = "#0"
   )
   @ValueChooserModel(SnowflakeAuthenticationMethodChooserValues.class)
   public SnowflakeAuthenticationMethod snowflakeAuthenticationMethod;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.CREDENTIAL,
      label = "User",
      displayPosition = 90,
      group = "#0",
      dependencies = {@Dependency(
   configName = "snowflakeAuthenticationMethod",
   triggeredByValues = {"CREDENTIALS", "KEYPAIR", "KEYPAIR_CONTENT", "OAUTH"}
)}
   )
   public CredentialValue user;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.CREDENTIAL,
      label = "Password",
      displayPosition = 120,
      group = "#0",
      dependencies = {@Dependency(
   configName = "snowflakeAuthenticationMethod",
   triggeredByValues = {"CREDENTIALS"}
)}
   )
   public CredentialValue password;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.CREDENTIAL,
      label = "Private Key Path",
      description = "Path to the private key file",
      displayPosition = 100,
      group = "#0",
      dependencies = {@Dependency(
   configName = "snowflakeAuthenticationMethod",
   triggeredByValues = {"KEYPAIR"}
)}
   )
   public CredentialValue privateKeyPemPath;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.CREDENTIAL,
      label = "Private Key Content",
      description = "Content of the private key file",
      displayPosition = 100,
      group = "#0",
      dependencies = {@Dependency(
   configName = "snowflakeAuthenticationMethod",
   triggeredByValues = {"KEYPAIR_CONTENT"}
)}
   )
   public CredentialValue privateKeyPemContent;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.CREDENTIAL,
      label = "Private Key Password",
      description = "Password required for the private key file (if any)",
      displayPosition = 140,
      group = "#0",
      dependencies = {@Dependency(
   configName = "snowflakeAuthenticationMethod",
   triggeredByValues = {"KEYPAIR", "KEYPAIR_CONTENT"}
)}
   )
   public CredentialValue privateKeyPassword;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.CREDENTIAL,
      label = "OAuth Token",
      description = "Either Snowflake Security Integration Access Token, Refresh Token or Code Grant might be specified. The Access Token has to be valid at the connection initialization time.",
      displayPosition = 110,
      group = "#0",
      dependencies = {@Dependency(
   configName = "snowflakeAuthenticationMethod",
   triggeredByValues = {"OAUTH"}
)}
   )
   public CredentialValue oauthToken;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.CREDENTIAL,
      label = "OAuth Client ID",
      description = "Snowflake Security Integration OAUTH_CLIENT_ID",
      displayPosition = 130,
      group = "#0",
      dependencies = {@Dependency(
   configName = "snowflakeAuthenticationMethod",
   triggeredByValues = {"OAUTH"}
)}
   )
   public CredentialValue oauthClientId;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.CREDENTIAL,
      label = "OAuth Client Secret",
      description = "Snowflake Security Integration OAUTH_CLIENT_SECRET",
      displayPosition = 150,
      group = "#0",
      dependencies = {@Dependency(
   configName = "snowflakeAuthenticationMethod",
   triggeredByValues = {"OAUTH"}
)}
   )
   public CredentialValue oauthClientSecret;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.CREDENTIAL,
      label = "OAuth Redirect URI",
      description = "Snowflake Security Integration OAUTH_REDIRECT_URI",
      displayPosition = 160,
      group = "#0",
      dependencies = {@Dependency(
   configName = "snowflakeAuthenticationMethod",
   triggeredByValues = {"OAUTH"}
)}
   )
   public CredentialValue oauthRedirectUri;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      label = "Role",
      description = "Name of the Snowflake role to use",
      type = Type.CREDENTIAL,
      defaultValue = "",
      displayPosition = 170,
      group = "#0"
   )
   public CredentialValue customSnowflakeRole;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.STRING,
      label = "Warehouse",
      displayPosition = 180,
      group = "#0",
      dependencies = {@Dependency(
   configName = "useCustomUrl",
   triggeredByValues = {"false"}
)}
   )
   public String warehouse;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.STRING,
      label = "Database",
      displayPosition = 190,
      group = "#0",
      dependencies = {@Dependency(
   configName = "useCustomUrl",
   triggeredByValues = {"false"}
)}
   )
   public String database;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.STRING,
      label = "Schema",
      displayPosition = 200,
      group = "#0",
      dependencies = {@Dependency(
   configName = "useCustomUrl",
   triggeredByValues = {"false"}
)}
   )
   public String schema;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.MODEL,
      label = "Connection Properties",
      displayPosition = 220,
      group = "#0"
   )
   @ListBeanModel
   public List connectionProperties = new ArrayList();

   public SnowflakeUrlBuilder getUrlBuilder() {
      if (this.urlBuilder == null) {
         if (this.useSnowflakeOrganizationURL) {
            this.urlBuilder = new SnowflakePreferredUrlBuilder(this);
         } else {
            this.urlBuilder = new SnowflakeLegacyUrlBuilder(this);
         }
      }

      return this.urlBuilder;
   }

   public String getRoleName() {
      return this.customSnowflakeRole != null ? this.customSnowflakeRole.get() : "";
   }

   public ConnectionConfigurationChooser getConnectionConfigurationChooser(String snowflakeConnectionSelection) {
      return new ConnectionConfigurationChooser(snowflakeConnectionSelection, this);
   }
}
