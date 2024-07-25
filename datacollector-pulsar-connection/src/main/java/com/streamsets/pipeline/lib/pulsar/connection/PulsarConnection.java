package com.streamsets.pipeline.lib.pulsar.connection;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.api.credential.CredentialValue;

@LimitedPrivate
@Unstable
@ConnectionDef(
   label = "Pulsar",
   type = "STREAMSETS_PULSAR",
   description = "Connects to Apache Pulsar",
   version = 2,
   upgraderDef = "upgrader/PulsarConnection.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR}
)
@ConfigGroups(PulsarConnectionGroups.class)
public class PulsarConnection {
   public static final String TYPE = "STREAMSETS_PULSAR";
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Pulsar URL",
      description = "Pulsar service URL. For example: pulsar://localhost:6650 or http://localhost:8080. If TLS is enabled, the URL must use pulsar+ssl protocol. For example: pulsar+ssl://localhost:6651",
      displayPosition = 10,
      defaultValue = "pulsar://localhost:6650",
      group = "PULSAR"
   )
   public CredentialValue serviceURL = () -> {
      return "";
   };
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Enable TLS",
      description = "Enable TLS authentication for this stage. If enabled, the Pulsar URL must use pulsar+ssl protocol. For example: pulsar+ssl://localhost:6651",
      displayPosition = 10,
      defaultValue = "false",
      group = "SECURITY"
   )
   public boolean tlsEnabled;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Use JWT",
      description = "Authenticates the client using JSON Web Tokens",
      displayPosition = 11,
      defaultValue = "false",
      group = "SECURITY",
      dependsOn = "tlsEnabled",
      triggeredByValue = {"true"}
   )
   public boolean jwtAuthEnabled;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Token",
      description = "Authentication token",
      displayPosition = 12,
      group = "SECURITY",
      dependsOn = "jwtAuthEnabled",
      triggeredByValue = {"true"}
   )
   public CredentialValue jwtToken = () -> {
      return "";
   };
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Enable Mutual Authentication",
      description = "Enable mutual TLS authentication for this stage",
      displayPosition = 20,
      defaultValue = "false",
      group = "SECURITY",
      dependencies = {@Dependency(
   configName = "tlsEnabled",
   triggeredByValues = {"true"}
)}
   )
   public boolean tlsAuthEnabled;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "CA Certificate PEM",
      description = "Certification Authority Certificate file path (Put a path relative to resources folder)",
      displayPosition = 30,
      defaultValue = "/pulsar-ca-cert.pem",
      group = "SECURITY",
      dependencies = {@Dependency(
   configName = "tlsEnabled",
   triggeredByValues = {"true"}
)}
   )
   public String caCertPem;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Client Certificate PEM",
      description = "Client Certificate file path (Put a path relative to resources folder)",
      displayPosition = 40,
      defaultValue = "/pulsar-client-cert.pem",
      group = "SECURITY",
      dependsOn = "tlsEnabled",
      triggeredByValue = {"true"},
      dependencies = {@Dependency(
   configName = "tlsEnabled",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "tlsAuthEnabled",
   triggeredByValues = {"true"}
)}
   )
   public String clientCertPem;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Client Key PEM",
      description = "Client Private Key file path (Put a path relative to resources folder)",
      displayPosition = 50,
      defaultValue = "/pulsar-client-key.pem",
      group = "SECURITY",
      dependsOn = "tlsEnabled",
      triggeredByValue = {"true"},
      dependencies = {@Dependency(
   configName = "tlsEnabled",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "tlsAuthEnabled",
   triggeredByValues = {"true"}
)}
   )
   public String clientKeyPem;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Use OAuth",
      description = "Authenticates the client using OAuth 2 access token.",
      displayPosition = 60,
      defaultValue = "false",
      group = "SECURITY"
   )
   public boolean useOauth;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Issuer URL",
      description = "URL of the application provider which allows the client to obtain an access token.",
      displayPosition = 70,
      group = "SECURITY",
      dependsOn = "useOauth",
      triggeredByValue = {"true"}
   )
   public CredentialValue issuerUrl = () -> {
      return "";
   };
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Credentials URL",
      description = "Path to credentials JSON file (Put a path relative to resources folder)",
      displayPosition = 80,
      defaultValue = "/credentials_file.json",
      group = "SECURITY",
      dependsOn = "useOauth",
      triggeredByValue = {"true"}
   )
   public String credentialsUrl;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Audience",
      description = "OAuth2 resource service identifier for the client.",
      displayPosition = 90,
      group = "SECURITY",
      dependsOn = "useOauth",
      triggeredByValue = {"true"}
   )
   public CredentialValue audience = () -> {
      return "";
   };
}
