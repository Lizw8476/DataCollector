package com.streamsets.pipeline.stage.origin.jdbc.cdc.description;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.jdbc.connection.OracleConnection;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.ConnectionTypeChooserValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.ConnectionTypeValues;
import java.util.ArrayList;
import java.util.List;

public class OracleCDCOriginConnectionConfigurationBean extends OracleConnection {
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.MODEL,
      label = "Connection Type",
      description = "Specify the connection settings using the supported Oracle patterns.",
      displayPosition = 10,
      group = "CONNECTION",
      defaultValue = "SERVICE_NAME"
   )
   @ValueChooserModel(ConnectionTypeChooserValues.class)
   public ConnectionTypeValues connectionType;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      label = "Host",
      description = "Host name or IP to connect to the database.",
      displayPosition = 20,
      group = "CONNECTION",
      defaultValue = "",
      dependsOn = "connectionType",
      triggeredByValue = {"SERVICE_NAME", "SYSTEM_IDENTIFIER"}
   )
   public String connectionHost;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.NUMBER,
      label = "Port",
      description = "Port to connect to the database.",
      displayPosition = 30,
      group = "CONNECTION",
      defaultValue = "1521",
      min = 1L,
      max = 65535L,
      dependsOn = "connectionType",
      triggeredByValue = {"SERVICE_NAME", "SYSTEM_IDENTIFIER"}
   )
   public int connectionPort;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      label = "Service Name",
      description = "Listener registered service name.",
      displayPosition = 40,
      group = "CONNECTION",
      defaultValue = "",
      dependsOn = "connectionType",
      triggeredByValue = {"SERVICE_NAME"}
   )
   public String serviceName;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      label = "System Identifier",
      description = "Unique system identifier of the database.",
      displayPosition = 40,
      group = "CONNECTION",
      defaultValue = "",
      dependsOn = "connectionType",
      triggeredByValue = {"SYSTEM_IDENTIFIER"}
   )
   public String systemIdentifier;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      label = "TNS Connection",
      description = "Connection specification using TNSNames pattern.",
      displayPosition = 40,
      group = "CONNECTION",
      defaultValue = "",
      dependsOn = "connectionType",
      triggeredByValue = {"TNS_CONNECTION"}
   )
   public String tnsConnection;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      label = "TNS Alias",
      description = "Connection alias as in local tnsnames.ora.",
      displayPosition = 40,
      group = "CONNECTION",
      defaultValue = "",
      dependsOn = "connectionType",
      triggeredByValue = {"TNS_ALIAS"}
   )
   public String tnsAlias;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      label = "Connection URL",
      description = "URL to connect to the database using JDBC template.",
      displayPosition = 40,
      group = "CONNECTION",
      defaultValue = "",
      dependsOn = "connectionType",
      triggeredByValue = {"CONNECTION_URL"}
   )
   public String connectionString;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.CREDENTIAL,
      label = "Username",
      description = "User to connect to the database.",
      displayPosition = 60,
      group = "CONNECTION",
      defaultValue = "",
      dependsOn = "useCredentials",
      triggeredByValue = {"true"}
   )
   public CredentialValue username;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.CREDENTIAL,
      label = "Password",
      description = "Password to connect to the database.",
      displayPosition = 70,
      group = "CONNECTION",
      defaultValue = "",
      dependsOn = "useCredentials",
      triggeredByValue = {"true"}
   )
   public CredentialValue password;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      label = "Use Credentials",
      description = "Provide user und password to connect to the database?",
      displayPosition = 80,
      group = "CONNECTION",
      defaultValue = "true"
   )
   public boolean useCredentials = true;

   public List init(Stage.Context context) {
      return new ArrayList();
   }
}
