package com.streamsets.pipeline.stage.connx;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.api.credential.CredentialValue;

@LimitedPrivate
@Unstable
@ConnectionDef(
   label = "CONNX",
   type = "STREAMSETS_CONNX",
   description = "Connects to Connx JDBC Server",
   version = 1,
   upgraderDef = "upgrader/ConnxConnectionUpgrader.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR}
)
@ConfigGroups(ConnxConnectionGroups.class)
public class ConnxConnection {
   public static final String TYPE = "STREAMSETS_CONNX";
   static final String DEFAULT_CONNECTION_STRING = "jdbc:connx:DD=<dsn>;Gateway=<gateway>;Port=<port>";
   public static final String CONNECTION_STRING_TEMPLATE = "jdbc:connx:DD=%s;Gateway=%s;Port=%s";
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Use Connection String",
      description = "Enables specifying a connection string to connect to the ConnX JDBC database instead of specifying additional properties.",
      displayPosition = 10,
      group = "JDBC"
   )
   public boolean useConnectionString;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      dependsOn = "useConnectionString",
      triggeredByValue = {"true"},
      defaultValue = "jdbc:connx:DD=<dsn>;Gateway=<gateway>;Port=<port>",
      label = "ConnX JDBC Connection String",
      displayPosition = 15,
      group = "JDBC"
   )
   public String connectionString;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Use Credentials",
      displayPosition = 15,
      group = "JDBC"
   )
   public boolean useCredentials;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.CREDENTIAL,
      dependsOn = "useCredentials",
      triggeredByValue = {"true"},
      label = "Username",
      displayPosition = 110,
      group = "CREDENTIALS"
   )
   public CredentialValue username;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.CREDENTIAL,
      dependsOn = "useCredentials",
      triggeredByValue = {"true"},
      label = "Password",
      displayPosition = 120,
      group = "CREDENTIALS"
   )
   public CredentialValue password;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      dependsOn = "useConnectionString",
      triggeredByValue = {"false"},
      label = "Gateway",
      description = "ConnX JDBC server gateway",
      displayPosition = 16,
      group = "JDBC"
   )
   public String gateway;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.NUMBER,
      dependsOn = "useConnectionString",
      triggeredByValue = {"false"},
      defaultValue = "7500",
      label = "Port",
      description = "ConnX JDBC server port",
      displayPosition = 17,
      group = "JDBC"
   )
   public int port;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      dependsOn = "useConnectionString",
      triggeredByValue = {"false"},
      label = "Database Name",
      displayPosition = 18,
      group = "JDBC"
   )
   public String database;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.BOOLEAN,
      label = "Use SSL",
      description = "Use SSL mode to connect to the server",
      defaultValue = "false",
      displayPosition = 20,
      group = "JDBC"
   )
   public boolean sslMode;

   public String getConnectionString() {
      String connectionString;
      if (this.useConnectionString) {
         connectionString = this.connectionString;
      } else {
         connectionString = String.format("jdbc:connx:DD=%s;Gateway=%s;Port=%s", this.database, this.gateway, this.port);
      }

      return connectionString;
   }

   public CredentialValue getUsername() {
      return this.username;
   }

   public CredentialValue getPassword() {
      return this.password;
   }

   public boolean useCredentials() {
      return this.useCredentials;
   }

   public boolean useSSL() {
      return this.sslMode;
   }
}
