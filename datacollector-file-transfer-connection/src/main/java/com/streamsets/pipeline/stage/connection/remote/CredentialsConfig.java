package com.streamsets.pipeline.stage.connection.remote;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;

public class CredentialsConfig {
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "NONE",
      label = "Authentication",
      description = "The authentication method to use to login to remote server",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   @ValueChooserModel(AuthenticationChooserValues.class)
   public Authentication auth;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Username",
      description = "Username to use to login to the remote server",
      displayPosition = 15,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "auth",
      triggeredByValue = {"PASSWORD", "PRIVATE_KEY"}
   )
   public CredentialValue username;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Password",
      description = "Password to use to login to the remote server. If private key is specified, that is used.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "auth",
      triggeredByValue = {"PASSWORD"}
   )
   public CredentialValue password;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "FILE",
      label = "Private Key Provider",
      description = "Provide the private key via a file or plain text",
      displayPosition = 25,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "auth",
      triggeredByValue = {"PRIVATE_KEY"}
   )
   @ValueChooserModel(PrivateKeyProviderChooserValues.class)
   public PrivateKeyProvider privateKeyProvider;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Private Key File",
      description = "Private key file to use to login to the remote server.",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "privateKeyProvider",
      triggeredByValue = {"FILE"}
   )
   public String privateKey;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Private Key",
      description = "Private key to use to login to the remote server",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "privateKeyProvider",
      triggeredByValue = {"PLAIN_TEXT"}
   )
   public CredentialValue privateKeyPlainText;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Private Key Passphrase",
      description = "Passphrase to use to decrypt the private key.",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "auth",
      triggeredByValue = {"PRIVATE_KEY"}
   )
   public CredentialValue privateKeyPassphrase;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Strict Host Checking",
      description = "If enabled, will only connect to the host if the host is in the known hosts file.",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependencies = {@Dependency(
   configName = "^",
   triggeredByValues = {"SFTP"}
)}
   )
   public boolean strictHostChecking;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Known Hosts file",
      description = "Full path to the file that lists the host keys of all known hosts.This must be specified if the strict host checking is enabled.",
      group = "#0",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      dependsOn = "strictHostChecking",
      triggeredByValue = {"true"}
   )
   public String knownHosts;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Use Client Certificate for FTPS",
      description = "Enable this if the FTPS Server requires mutual authentication. The client will need to provide a keystore file containing the client certificate.",
      displayPosition = 70,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "protocol^",
      triggeredByValue = {"FTPS"}
   )
   public boolean useFTPSClientCert;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "ALLOW_ALL",
      label = "FTPS Truststore Provider",
      description = "Providing a Truststore allows the client to verify the FTPS Server's certificate. \"Allow All\" will allow any certificate, skipping validation. \"File\" will allow providing a truststore file containing the certificate. \"Remote Truststore\" allows providing a list of trusted certificates to build the truststore\"JVM Default\" will use the JVM's default truststore.",
      displayPosition = 80,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "protocol^",
      triggeredByValue = {"FTPS"}
   )
   @ValueChooserModel(FTPSTrustStoreChooserValues.class)
   public FTPSTrustStore ftpsTrustStoreProvider;

   public CredentialsConfig() {
      this.auth = Authentication.NONE;
      this.privateKeyProvider = PrivateKeyProvider.FILE;
      this.ftpsTrustStoreProvider = FTPSTrustStore.ALLOW_ALL;
   }
}
