package com.streamsets.pipeline.lib.remote;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.tls.CredentialValueBean;
import com.streamsets.pipeline.lib.tls.KeyStoreType;
import com.streamsets.pipeline.lib.tls.KeyStoreTypeChooserValues;
import com.streamsets.pipeline.stage.connection.remote.RemoteConnection;

import javax.management.monitor.StringMonitorMBean;
import java.util.ArrayList;
import java.util.List;

public class RemoteConfigBean {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_REMOTE_FILE",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "#0",
      displayPosition = 5
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public RemoteConnection connection;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Path Relative to User Home Directory",
      description = "If checked, the path is resolved relative to the logged in user's home directory, if a username is entered in the Credentials tab or in the URL.",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public boolean userDirIsRoot = true;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Create Path",
      description = "If checked, the path will be created if it does not exist",
      displayPosition = 30,
      group = "#0"
   )
   public boolean createPathIfNotExists;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      description = "Use a keystore built from a specified private key and certificate chain instead of loading from a local file",
      label = "Use Remote Keystore",
      displayPosition = 71,
      group = "#1",
      dependsOn = "connection.credentials.useFTPSClientCert",
      triggeredByValue = {"true"}
   )
   public boolean useRemoteKeyStore;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "FTPS Client Certificate Keystore File",
      description = "Full path to the keystore file containing the client certificate",
      displayPosition = 72,
      displayMode = DisplayMode.BASIC,
      group = "#1",
      dependencies = {@Dependency(
   configName = "connection.credentials.useFTPSClientCert",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "useRemoteKeyStore",
   triggeredByValues = {"false"}
)}
   )
   public String ftpsClientCertKeystoreFile;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      description = "Private Key used in the keystore",
      label = "Private Key",
      displayPosition = 73,
      displayMode = DisplayMode.BASIC,
      group = "#1",
      dependencies = {@Dependency(
   configName = "connection.credentials.useFTPSClientCert",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "useRemoteKeyStore",
   triggeredByValues = {"true"}
)}
   )
   public CredentialValue ftpsPrivateKey;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      description = "Certificate chain used in the keystore",
      label = "Certificate Chain",
      displayPosition = 74,
      group = "#1",
      dependencies = {@Dependency(
   configName = "connection.credentials.useFTPSClientCert",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "useRemoteKeyStore",
   triggeredByValues = {"true"}
)}
   )
   @ListBeanModel
   public List<CredentialValueBean> ftpsCertificateChain = new ArrayList();
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "JKS",
      label = "FTPS Client Certificate Keystore Type",
      description = "The FTPS Client Certificate Keystore type",
      displayPosition = 74,
      displayMode = DisplayMode.BASIC,
      group = "#1",
      dependencies = {@Dependency(
   configName = "connection.credentials.useFTPSClientCert",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "useRemoteKeyStore",
   triggeredByValues = {"false"}
)}
   )
   @ValueChooserModel(KeyStoreTypeChooserValues.class)
   public KeyStoreType ftpsClientCertKeystoreType;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "FTPS Client Certificate Keystore Password",
      description = "The password to the FTPS Client Certificate Keystore File, if applicable.  Using a password is highly recommended for security reasons.",
      displayPosition = 75,
      displayMode = DisplayMode.BASIC,
      group = "#1",
      dependencies = {@Dependency(
   configName = "connection.credentials.useFTPSClientCert",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "useRemoteKeyStore",
   triggeredByValues = {"false"}
)}
   )
   public CredentialValue ftpsClientCertKeystorePassword;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "FTPS Truststore File",
      description = "Full path to the truststore file containing the server certificate",
      displayPosition = 81,
      displayMode = DisplayMode.BASIC,
      group = "#1",
      dependsOn = "connection.credentials.ftpsTrustStoreProvider",
      triggeredByValue = {"FILE"}
   )
   public String ftpsTruststoreFile;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      description = "Trusted certificates used in the truststore",
      label = "Trusted Certificates",
      displayPosition = 82,
      group = "#1",
      dependsOn = "connection.credentials.ftpsTrustStoreProvider",
      triggeredByValue = {"REMOTE_TRUSTSTORE"}
   )
   @ListBeanModel
   public List<CredentialValueBean> ftpsTrustedCertificates;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "JKS",
      label = "FTPS Truststore Type",
      description = "The FTPS Truststore type",
      displayPosition = 83,
      displayMode = DisplayMode.BASIC,
      group = "#1",
      dependsOn = "connection.credentials.ftpsTrustStoreProvider",
      triggeredByValue = {"FILE"}
   )
   @ValueChooserModel(KeyStoreTypeChooserValues.class)
   public KeyStoreType ftpsTruststoreType;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "FTPS Truststore Password",
      description = "The password to the FTPS Truststore file, if applicable.  Using a password is highly recommended for security reasons.",
      displayPosition = 84,
      displayMode = DisplayMode.BASIC,
      group = "#1",
      dependsOn = "connection.credentials.ftpsTrustStoreProvider",
      triggeredByValue = {"FILE"}
   )
   public CredentialValue ftpsTruststorePassword;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Disable Read Ahead Stream",
      description = "If checked, disable the read-ahead streaming functionality of the SSH client.  Disable if experiencing problems with larger files (ex: in whole file).  Note that this will also result in significantly reducing performance.",
      displayPosition = 100,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependencies = {@Dependency(
   configName = "connection.protocol",
   triggeredByValues = {"SFTP"}
)}
   )
   public boolean disableReadAheadStream;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "0",
      label = "Socket Timeout",
      description = "The socket timeout in seconds. A value of 0 indicates no timeout.",
      displayPosition = 110,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      min = 0L
   )
   public int socketTimeout;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "0",
      label = "Connection Timeout",
      description = "The connection establishment timeout in seconds. A value of 0 indicates no timeout.",
      displayPosition = 111,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      min = 0L
   )
   public int connectionTimeout;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "0",
      label = "Data Timeout",
      description = "The data transmission timeout in seconds. A value of 0 indicates no timeout.",
      displayPosition = 112,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      min = 0L
   )
   public int dataTimeout;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "0",
      label = "Maximum Connection Inactivity Time",
      description = "Seconds of inactivity before SFTP connections are reset. A value of 0 indicates no timeout.",
      displayPosition = 113,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      min = 0L,
      dependencies = {@Dependency(
   configName = "connection.protocol",
   triggeredByValues = {"SFTP"}
)}
   )
   public int maxConnectionInactivity;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      defaultValue = "_tmp_",
      label = "Temporary Prefix",
      description = "Prefix for temporary files created when a write is in progress. Indicates that a file is not completely written. The prefix is removed when the write is complete",
      displayPosition = 140,
      group = "#0"
   )
   public String configuredPrefix;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "User Consent For Prefix Omission",
      description = "Indicates user consent for omitting a prefix for temporary files. When omitting prefixes, in-progress temporary files can easily be mistaken for fully-written files. This can lead to data loss if downstream systems access the files before they are fully written. Enable only when you perform independent verification of completion.",
      displayPosition = 145,
      group = "#0"
   )
   public boolean agreementToUseEmptyPrefix;

   public RemoteConfigBean() {
      this.ftpsClientCertKeystoreType = KeyStoreType.JKS;
      this.ftpsClientCertKeystorePassword = () -> {
         return "";
      };
      this.ftpsTrustedCertificates = new ArrayList();
      this.ftpsTruststoreType = KeyStoreType.JKS;
      this.ftpsTruststorePassword = () -> {
         return "";
      };
      this.socketTimeout = 0;
      this.connectionTimeout = 0;
      this.dataTimeout = 0;
      this.maxConnectionInactivity = 0;
      this.configuredPrefix = "_tmp_";
   }
}
