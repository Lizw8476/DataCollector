package com.streamsets.pipeline.lib.opcuaclient.connection;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.tls.TlsConfigBean;

@LimitedPrivate
@Unstable
@ConnectionDef(
   label = "OPC UA Client",
   type = "STREAMSETS_OPC_UA_CLIENT",
   description = "Connects to OPC UA Server",
   version = 3,
   upgraderDef = "upgrader/OpcUaClientConnectionUpgrader.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR, ConnectionEngine.TRANSFORMER}
)
@ConfigGroups(OpcUaClientConnectionGroups.class)
public class OpcUaClientConnection {
   public static final String TYPE = "STREAMSETS_OPC_UA_CLIENT";
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Resource URL",
      defaultValue = "opc.tcp://localhost:12686/example",
      description = "Specify the OPC UA resource URL",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "OPC_UA"
   )
   public CredentialValue resourceUrl;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Override Host",
      description = "Override the host information with the value of the resource URL",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "OPC_UA"
   )
   public boolean overrideHost;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Application URI",
      defaultValue = "urn:sdc:pipeline:verifier",
      description = "Specify the OPC UA resource URL. This Uri must match the URI of the certificate used",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "SECURITY",
      dependsOn = "tlsConfig.tlsEnabled",
      triggeredByValue = {"true"}
   )
   public CredentialValue applicationUri;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Use Username and Password",
      description = "Enables non-anonymous authentication",
      displayPosition = 81,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public boolean useUsernameAndPassword;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Username",
      displayPosition = 82,
      displayMode = DisplayMode.BASIC,
      group = "SECURITY",
      dependsOn = "useUsernameAndPassword",
      triggeredByValue = {"true"}
   )
   public CredentialValue username;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Password",
      displayPosition = 83,
      displayMode = DisplayMode.BASIC,
      group = "SECURITY",
      dependsOn = "useUsernameAndPassword",
      triggeredByValue = {"true"}
   )
   public CredentialValue password;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Security Policy",
      defaultValue = "NONE",
      displayPosition = 70,
      displayMode = DisplayMode.BASIC,
      group = "SECURITY"
   )
   @ValueChooserModel(SecurityPolicyChooserValues.class)
   public SecurityPolicyValues securityPolicy;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Client Private Key Alias",
      defaultValue = "client-ai",
      description = "An alias is specified when you add an entity to the keystore using the -genseckey command to generate a secret key, -genkeypair command to generate a key pair (public and private key).",
      displayPosition = 80,
      displayMode = DisplayMode.BASIC,
      group = "SECURITY"
   )
   public String clientKeyAlias;
   @ConfigDefBean(
      groups = {"SECURITY"}
   )
   public TlsConfigBean tlsConfig;

   public OpcUaClientConnection() {
      this.securityPolicy = SecurityPolicyValues.NONE;
      this.clientKeyAlias = "client-ai";
      this.tlsConfig = new TlsConfigBean();
   }
}
