package com.streamsets.pipeline.stage.common.mongodb.atlas;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.api.credential.CredentialValue;

@LimitedPrivate
@Unstable
@ConnectionDef(
   label = "MongoDB Atlas",
   type = "STREAMSETS_MONGODB_ATLAS",
   description = "Connects to MongoDB Atlas databases",
   version = 1,
   upgraderDef = "upgrader/MongoDBAtlasConnectionUpgrader.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR}
)
@ConfigGroups(MongoDBConnectionGroups.class)
public class MongoDBAtlasConnection {
   public static final String TYPE = "STREAMSETS_MONGODB_ATLAS";
   @ConfigDef(
      type = Type.STRING,
      label = "Connection String",
      description = "Enter an SRV or Standard connection string. For Atlas, retrieve the URL from your Atlas cluster settings.For self-managed clusters use the format: mongodb://host1[:port1][,host2[:port2],...[,hostN[:portN]]][/[database][?options]]",
      required = true,
      defaultValue = "",
      group = "CONNECTION",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC
   )
   public String connectionString;
   @ConfigDef(
      type = Type.MODEL,
      label = "Compression Algorithm",
      description = "Compression algorithm used to communicate with MongoDB",
      defaultValue = "SNAPPY",
      required = false,
      group = "ADVANCED",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED
   )
   @ValueChooserModel(CompressionTypeChooserValues.class)
   public CompressionType compressionType;
   @ConfigDef(
      type = Type.MODEL,
      label = "TLS Mode",
      description = "Sets appropriate SSL configurations for connections to an SSL/TLS enabled self-managed cluster",
      defaultValue = "ATLAS",
      required = false,
      group = "CONNECTION",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   @ValueChooserModel(TLSModeChooserValues.class)
   public TLSMode tlsMode;
   @ConfigDef(
      type = Type.BOOLEAN,
      label = "SSL Invalid Host Name Allowed",
      description = "Disables validation of hostnames in certificate. Allows connection even if the hostname in the server certificates do not match the server's host",
      defaultValue = "false",
      required = false,
      group = "CONNECTION",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "tlsMode",
   triggeredByValues = {"SERVER_VALIDATION", "SERVER_AND_CLIENT_VALIDATION"}
)}
   )
   public boolean tlsInvalidHostNameAllowed;
   @ConfigDef(
      type = Type.MODEL,
      label = "Certificate Mode",
      description = "Specifies how to locate certificates",
      defaultValue = "FILE",
      required = false,
      group = "CONNECTION",
      displayPosition = 40,
      dependencies = {@Dependency(
   configName = "tlsMode",
   triggeredByValues = {"SERVER_VALIDATION", "SERVER_AND_CLIENT_VALIDATION"}
)},
      displayMode = DisplayMode.BASIC
   )
   @ValueChooserModel(CertificateModeChooserValues.class)
   public CertificateMode tlsCertificateMode;
   @ConfigDef(
      type = Type.CREDENTIAL,
      label = "Certificate Authority",
      description = "Paste the full certificate value here, starting with -----BEGIN CERTIFICATE-----",
      required = false,
      group = "CONNECTION",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "tlsMode",
   triggeredByValues = {"SERVER_VALIDATION", "SERVER_AND_CLIENT_VALIDATION"}
), @Dependency(
   configName = "tlsCertificateMode",
   triggeredByValues = {"EMBEDDED"}
)}
   )
   public CredentialValue tlsCAEmbedded;
   @ConfigDef(
      type = Type.STRING,
      label = "Certificate Authority",
      description = "Provide a path to the certificate file.  Relative paths are relative to the SDC_RESOURCES directory",
      required = false,
      group = "CONNECTION",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "tlsMode",
   triggeredByValues = {"SERVER_VALIDATION", "SERVER_AND_CLIENT_VALIDATION"}
), @Dependency(
   configName = "tlsCertificateMode",
   triggeredByValues = {"FILE"}
)}
   )
   public String tlsCAPath;
   @ConfigDef(
      type = Type.CREDENTIAL,
      label = "Certificate Authority Password",
      description = "Password to access the Certificate Authority file, if encrypted",
      required = false,
      group = "CONNECTION",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "tlsMode",
   triggeredByValues = {"SERVER_VALIDATION", "SERVER_AND_CLIENT_VALIDATION"}
), @Dependency(
   configName = "tlsCertificateMode",
   triggeredByValues = {"FILE"}
)}
   )
   public CredentialValue tlsCaPassword;
   @ConfigDef(
      type = Type.CREDENTIAL,
      label = "Client Certificate",
      description = "Paste the full certification value here, starting with -----BEGIN CERTIFICATE----- ",
      required = false,
      group = "CONNECTION",
      displayPosition = 70,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "tlsMode",
   triggeredByValues = {"SERVER_AND_CLIENT_VALIDATION"}
), @Dependency(
   configName = "tlsCertificateMode",
   triggeredByValues = {"EMBEDDED"}
)}
   )
   public CredentialValue tlsClientCertificateEmbedded;
   @ConfigDef(
      type = Type.STRING,
      label = "Client Certificate",
      description = "Provide a path to the certificate file. Relative paths are relative to the SDC_RESOURCES directory",
      required = false,
      group = "CONNECTION",
      displayPosition = 70,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "tlsMode",
   triggeredByValues = {"SERVER_AND_CLIENT_VALIDATION"}
), @Dependency(
   configName = "tlsCertificateMode",
   triggeredByValues = {"FILE"}
)}
   )
   public String tlsClientCertificatePath;
   @ConfigDef(
      type = Type.CREDENTIAL,
      label = "Client Private Key",
      description = "Paste the full key value here, starting with -----BEGIN PRIVATE KEY----- ",
      required = false,
      group = "CONNECTION",
      displayPosition = 80,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "tlsMode",
   triggeredByValues = {"SERVER_AND_CLIENT_VALIDATION"}
), @Dependency(
   configName = "tlsCertificateMode",
   triggeredByValues = {"EMBEDDED"}
)}
   )
   public CredentialValue tlsClientPrivateKeyEmbedded;
   @ConfigDef(
      type = Type.STRING,
      label = "Client Private Key",
      description = "Provide a path to the key file. Relative paths are relative to the SDC_RESOURCES directory",
      required = false,
      group = "CONNECTION",
      displayPosition = 80,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "tlsMode",
   triggeredByValues = {"SERVER_AND_CLIENT_VALIDATION"}
), @Dependency(
   configName = "tlsCertificateMode",
   triggeredByValues = {"FILE"}
)}
   )
   public String tlsClientPrivateKeyPath;
   @ConfigDef(
      type = Type.CREDENTIAL,
      label = "Private Key Password",
      description = "Password to access the Private Key file, if encrypted",
      required = false,
      group = "CONNECTION",
      displayPosition = 90,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "tlsMode",
   triggeredByValues = {"SERVER_AND_CLIENT_VALIDATION"}
), @Dependency(
   configName = "tlsCertificateMode",
   triggeredByValues = {"FILE"}
)}
   )
   public CredentialValue tlsClientPrivateKeyPassword;
   @ConfigDef(
      type = Type.MODEL,
      label = "Authentication Method",
      defaultValue = "USERNAME_PASSWORD",
      required = true,
      group = "CREDENTIALS",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC
   )
   @ValueChooserModel(AuthenticationMethodChooserValues.class)
   public AuthenticationMethod authenticationMethod;
   @ConfigDef(
      type = Type.CREDENTIAL,
      label = "Username",
      required = true,
      dependsOn = "authenticationMethod",
      triggeredByValue = {"USERNAME_PASSWORD", "LDAP"},
      group = "CREDENTIALS",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   public CredentialValue username;
   @ConfigDef(
      type = Type.CREDENTIAL,
      label = "Password",
      required = true,
      dependsOn = "authenticationMethod",
      triggeredByValue = {"USERNAME_PASSWORD", "LDAP"},
      group = "CREDENTIALS",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC
   )
   public CredentialValue password;
   @ConfigDef(
      type = Type.STRING,
      label = "Authentication Database",
      description = "Database name associated with the user's credentials.",
      defaultValue = "admin",
      required = false,
      dependsOn = "authenticationMethod",
      triggeredByValue = {"USERNAME_PASSWORD"},
      group = "CREDENTIALS",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC
   )
   public String authSource;
   @ConfigDef(
      type = Type.MODEL,
      label = "Authentication Mechanism",
      description = "Default allows client to negotiate with server. Any other choice forces client to use that mechanism.",
      defaultValue = "DEFAULT",
      dependsOn = "authenticationMethod",
      triggeredByValue = {"USERNAME_PASSWORD"},
      required = true,
      group = "CREDENTIALS",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC
   )
   @ValueChooserModel(AuthenticationMechanismChooserValues.class)
   public AuthenticationMechanism authenticationMechanism;

   public MongoDBAtlasConnection() {
      this.compressionType = CompressionType.SNAPPY;
      this.tlsMode = TLSMode.ATLAS;
      this.tlsInvalidHostNameAllowed = false;
      this.tlsCertificateMode = CertificateMode.FILE;
      this.tlsCAEmbedded = () -> {
         return "";
      };
      this.tlsCAPath = "";
      this.tlsCaPassword = () -> {
         return "";
      };
      this.tlsClientCertificateEmbedded = () -> {
         return "";
      };
      this.tlsClientCertificatePath = "";
      this.tlsClientPrivateKeyEmbedded = () -> {
         return "";
      };
      this.tlsClientPrivateKeyPath = "";
      this.tlsClientPrivateKeyPassword = () -> {
         return "";
      };
      this.authenticationMethod = AuthenticationMethod.USERNAME_PASSWORD;
      this.username = () -> {
         return "";
      };
      this.password = () -> {
         return "";
      };
      this.authSource = "admin";
      this.authenticationMechanism = AuthenticationMechanism.DEFAULT;
   }
}
