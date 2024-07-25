package com.streamsets.pipeline.stage.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.jdbc.connection.OracleConnection;

public class OracleBrandedConnection extends OracleConnection {
   static final String DEFAULT_CONNECTION_STRING = "jdbc:oracle:thin:@<hostName>:1521/<databaseName>";
   public static final String DRIVER_NAME = "oracle.jdbc.driver.OracleDriver";
   private static final String CONNECTION_STRING_TEMPLATE = "jdbc:oracle:thin:@(DESCRIPTION=(ADDRESS_LIST=(ADDRESS=(PROTOCOL=%s) (HOST=%s) (PORT=%d))) (CONNECT_DATA= (SERVICE_NAME=%s)) %s)";
   private static final String PROTOCOL = "tcp";
   private static final String SECURE_PROTOCOL = "tcps";
   private static final String CONNECTION_SCHEME_DISTINGUISHED_NAME = "(SECURITY=(SSL_SERVER_CERT_DN=%s))";
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Use Connection String",
      description = "Enables specifying a connection string to connect to the Oracle database instead of specifying additional properties.",
      displayPosition = 15,
      group = "JDBC"
   )
   public boolean useConnectionString = false;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      dependsOn = "useConnectionString",
      triggeredByValue = {"true"},
      defaultValue = "jdbc:oracle:thin:@<hostName>:1521/<databaseName>",
      label = "Oracle JDBC Connection String",
      displayPosition = 10,
      group = "JDBC"
   )
   public String connectionString = "jdbc:oracle:thin:@<hostName>:1521/<databaseName>";
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Use Credentials",
      displayPosition = 15,
      group = "JDBC"
   )
   public boolean useCredentials = true;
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
      label = "Hostname",
      description = "Oracle server hostname",
      displayPosition = 10,
      group = "JDBC"
   )
   public String hostname;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.NUMBER,
      dependsOn = "useConnectionString",
      triggeredByValue = {"false"},
      defaultValue = "1521",
      label = "Port",
      description = "Oracle server port",
      displayPosition = 11,
      group = "JDBC"
   )
   public int port;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      dependsOn = "useConnectionString",
      triggeredByValue = {"false"},
      label = "Service Name",
      displayPosition = 12,
      group = "JDBC"
   )
   public String serviceName;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Encrypt Connection",
      description = "Encrypt the connection using SSL",
      displayPosition = 10,
      group = "ENCRYPTION"
   )
   public boolean isEncryptedConnection = false;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      label = "Server Certificate PEM",
      description = "Contents of the server certificate in PEM format used to verify the server certificate",
      displayPosition = 20,
      group = "ENCRYPTION",
      dependencies = {@Dependency(
   configName = "isEncryptedConnection",
   triggeredByValues = {"true"}
)}
   )
   public String serverCertificatePem = "";
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      label = "Cipher Suites",
      description = "Supported cipher suites separated by commas",
      displayPosition = 31,
      group = "ENCRYPTION",
      dependencies = {@Dependency(
   configName = "isEncryptedConnection",
   triggeredByValues = {"true"}
)}
   )
   public String cipherSuites = "";
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Verify Hostname ",
      description = "Verify that the host name specified in the connection string matches the CN in the server certificate",
      displayPosition = 32,
      group = "ENCRYPTION",
      dependencies = {@Dependency(
   configName = "isEncryptedConnection",
   triggeredByValues = {"true"}
)}
   )
   public boolean verifyHostname = true;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      label = "SSL Distinguished Name",
      description = "Distinguished name (DN) of the server that must match the DN in the server certificate",
      displayPosition = 33,
      group = "ENCRYPTION",
      dependsOn = "verifyHostname",
      triggeredByValue = {"true"}
   )
   public String distinguishedName = "";

   public String getConnectionStringTemplate() {
      return "jdbc:oracle:thin:@(DESCRIPTION=(ADDRESS_LIST=(ADDRESS=(PROTOCOL=%s) (HOST=%s) (PORT=%d))) (CONNECT_DATA= (SERVICE_NAME=%s)) %s)";
   }

   public String getConnectionString() {
      String connectionString;
      if (!this.useConnectionString && !this.hostname.isEmpty() && !this.serviceName.isEmpty()) {
         connectionString = String.format("jdbc:oracle:thin:@(DESCRIPTION=(ADDRESS_LIST=(ADDRESS=(PROTOCOL=%s) (HOST=%s) (PORT=%d))) (CONNECT_DATA= (SERVICE_NAME=%s)) %s)", this.getProtocol(), this.hostname, this.port, this.serviceName, this.isEncryptedConnection && this.verifyHostname ? String.format("(SECURITY=(SSL_SERVER_CERT_DN=%s))", this.distinguishedName) : "");
      } else {
         connectionString = this.connectionString;
      }

      return connectionString;
   }

   public boolean getIsEncryptedConnection() {
      return this.isEncryptedConnection;
   }

   public boolean getVerifyConnection() {
      return this.verifyHostname;
   }

   public String getCipherSuites() {
      return this.cipherSuites;
   }

   public String getServerCertificatePem() {
      return this.serverCertificatePem;
   }

   public String getProtocol() {
      return this.isEncryptedConnection ? "tcps" : "tcp";
   }

   public CredentialValue getUsername() {
      return this.username;
   }

   public CredentialValue getPassword() {
      return this.password;
   }

   public String getServiceName() {
      return this.serviceName;
   }

   public boolean useCredentials() {
      return this.useCredentials;
   }
}
