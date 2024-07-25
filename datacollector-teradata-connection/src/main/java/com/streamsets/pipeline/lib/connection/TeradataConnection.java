package com.streamsets.pipeline.lib.connection;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.api.credential.CredentialValue;

@ConfigGroups(Groups.class)
@ConnectionDef(
   label = "Teradata",
   type = "STREAMSETS_TERADATA",
   description = "Connects to Teradata",
   version = 1,
   upgraderDef = "upgrader/TeradataConnection.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR}
)
@LimitedPrivate
@Unstable
public class TeradataConnection {
   public static final String TYPE = "STREAMSETS_TERADATA";
   public static final String JDBC_DEFAULT = "jdbc:teradata://<server-hostname>";
   @ConfigDef(
      required = true,
      defaultValue = "jdbc:teradata://<server-hostname>",
      type = Type.STRING,
      label = "JDBC URL",
      description = "JDBC URL to connect to Teradata",
      displayPosition = 20,
      group = "#0"
   )
   public String connectionString;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "User",
      description = "User to connect to Teradata",
      displayPosition = 40,
      group = "#0"
   )
   public CredentialValue username;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Password",
      description = "Password to connect to Teradata",
      displayPosition = 45,
      group = "#0"
   )
   public CredentialValue password;
}
