package com.streamsets.pipeline.stage.common.mongodb;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.api.credential.CredentialValue;

@LimitedPrivate
@Unstable
@ConnectionDef(
   label = "MongoDB",
   type = "STREAMSETS_MONGODB",
   description = "Connects to MongoDB",
   version = 1,
   upgraderDef = "upgrader/MongoDBConnection.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR}
)
@ConfigGroups(MongoDBConnectionGroups.class)
public class MongoDBConnection {
   public static final String TYPE = "STREAMSETS_MONGODB";
   @ConfigDef(
      type = Type.STRING,
      label = "Connection String",
      description = "Use format mongodb://host1[:port1][,host2[:port2],...[,hostN[:portN]]][/[database][?options]]",
      required = true,
      group = "MONGODB",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC
   )
   public String connectionString;
   @ConfigDef(
      type = Type.MODEL,
      label = "Authentication Type",
      defaultValue = "NONE",
      required = true,
      group = "CREDENTIALS",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC
   )
   @ValueChooserModel(AuthenticationTypeChooserValues.class)
   public AuthenticationType authenticationType;
   @ConfigDef(
      type = Type.CREDENTIAL,
      label = "Username",
      required = true,
      dependsOn = "authenticationType",
      triggeredByValue = {"USER_PASS", "LDAP"},
      group = "CREDENTIALS",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC
   )
   public CredentialValue username;
   @ConfigDef(
      type = Type.CREDENTIAL,
      label = "Password",
      required = true,
      dependsOn = "authenticationType",
      triggeredByValue = {"USER_PASS", "LDAP"},
      group = "CREDENTIALS",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC
   )
   public CredentialValue password;
   @ConfigDef(
      type = Type.STRING,
      label = "Authentication Source",
      description = "For delegated authentication, specify alternate database name. Leave blank for normal authentication",
      required = false,
      dependsOn = "authenticationType",
      triggeredByValue = {"USER_PASS"},
      group = "CREDENTIALS",
      displayPosition = 65,
      displayMode = DisplayMode.BASIC
   )
   public String authSource = "";
   @ConfigDef(
      type = Type.MODEL,
      label = "Authentication Mechanism",
      defaultValue = "DEFAULT",
      required = true,
      group = "CREDENTIALS",
      displayPosition = 41,
      displayMode = DisplayMode.BASIC,
      dependsOn = "authenticationType",
      triggeredByValue = {"LDAP"}
   )
   @ValueChooserModel(AuthenticationMechanismChooserValues.class)
   public AuthenticationMechanism authenticationMechanism;
   @ConfigDef(
      type = Type.BOOLEAN,
      label = "SSL Enabled",
      description = "Sets whether to use SSL",
      defaultValue = "false",
      required = false,
      group = "ADVANCED",
      displayPosition = 180,
      displayMode = DisplayMode.ADVANCED
   )
   public boolean sslEnabled;
   @ConfigDef(
      type = Type.BOOLEAN,
      label = "SSL Invalid Host Name Allowed",
      description = "Define whether invalid host names should be allowed",
      defaultValue = "false",
      required = false,
      group = "ADVANCED",
      displayPosition = 190,
      displayMode = DisplayMode.ADVANCED
   )
   public boolean sslInvalidHostNameAllowed;

   public MongoDBConnection() {
      this.authenticationMechanism = AuthenticationMechanism.DEFAULT;
      this.sslEnabled = false;
      this.sslInvalidHostNameAllowed = false;
   }
}
