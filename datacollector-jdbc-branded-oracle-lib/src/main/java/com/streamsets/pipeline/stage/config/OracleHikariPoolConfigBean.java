package com.streamsets.pipeline.stage.config;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableSet;
import com.streamsets.datacollector.security.KeyStoreBuilder;
import com.streamsets.datacollector.security.KeyStoreIO;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.jdbc.BasicConnectionString;
import com.streamsets.pipeline.lib.jdbc.HikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.multithread.DatabaseVendor;
import com.streamsets.pipeline.stage.destination.definitions.OracleDataConfig;
import com.streamsets.pipeline.stage.destination.definitions.OracleOperationChooserValues;
import com.streamsets.pipeline.stage.destination.definitions.OracleOperationType;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Iterator;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import org.eclipse.collections.impl.factory.Sets;

public class OracleHikariPoolConfigBean extends HikariPoolConfigBean {
   private static final String TRUSTSTORE_TYPE = "javax.net.ssl.trustStoreType";
   private static final String TRUSTSTORE = "javax.net.ssl.trustStore";
   private static final String TRUSTSTORE_PASSWORD = "javax.net.ssl.trustStorePassword";
   private static final String SSL_CLIENT_AUTHENTICATION = "oracle.net.ssl_client_authentication";
   private static final String SSL_CIPHER_SUITES = "oracle.net.ssl_cipher_suites";
   private static final String SSL_SERVER_DN_MATCH = "oracle.net.ssl_server_dn_match";
   private static final String CONNECTION_STRING_PROTOCOL = "jdbc:oracle:thin:@(DESCRIPTION=(ADDRESS_LIST=(ADDRESS=(PROTOCOL=";
   private static final String CONNECTION_STRING_BASIC = ") (HOST=%s) (PORT=%d))) %s";
   private static final String DEFAULT_CONNECTION_REGEX = "jdbc\\:oracle\\:thin\\:\\@\\(DESCRIPTION\\=\\(ADDRESS_LIST\\=\\(ADDRESS\\=\\(PROTOCOL\\=%s\\) \\(HOST\\=";
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_ORACLE",
      defaultValue = "MANUAL",
      label = "Connection",
      description = "Connection specification model",
      group = "JDBC",
      displayPosition = 1
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public OracleBrandedConnection connection;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      defaultValue = "INSERT",
      label = "Default Operation",
      description = "Default operation to perform if sdc.operation.type is not set in record header.",
      displayPosition = 50,
      group = "JDBC"
   )
   @ValueChooserModel(OracleOperationChooserValues.class)
   public OracleOperationType defaultOperation;
   @ConfigDefBean
   public OracleDataConfig dataConfig;
   private Properties encryptionProperties;
   private static final Set BLACKLISTED_PROPS = ImmutableSet.of("javax.net.ssl.trustStoreType", "javax.net.ssl.trustStore", "javax.net.ssl.trustStorePassword", "oracle.net.ssl_client_authentication", "oracle.net.ssl_server_dn_match");

   public OracleHikariPoolConfigBean() {
      this.defaultOperation = OracleOperationType.INSERT;
   }

   public OracleBrandedConnection getConnection() {
      return this.connection;
   }

   public OracleDataConfig getDataConfig() {
      return this.dataConfig;
   }

   @VisibleForTesting
   Properties getEncryptionProperties() {
      return this.encryptionProperties;
   }

   public Properties getDriverProperties() throws StageException {
      Properties properties = super.getDriverProperties();
      if (this.getConnection().getIsEncryptedConnection()) {
         properties.putAll(this.getEncryptionProperties());
      }

      return properties;
   }

   @VisibleForTesting
   List superValidateConfigs(Stage.Context context) {
      return super.validateConfigs(context);
   }

   public List validateConfigs(Stage.Context context) {
      List issues = this.superValidateConfigs(context);

      try {
         if (this.getConnection().getIsEncryptedConnection()) {
            this.validatePem(this.getConnection().getServerCertificatePem());
            this.encryptionProperties = new Properties();
            KeyStoreBuilder builder = (new KeyStoreBuilder()).addCertificatePem(this.getConnection().getServerCertificatePem());
            KeyStoreIO.KeyStoreFile jks = KeyStoreIO.save(builder.build());
            this.encryptionProperties.setProperty("javax.net.ssl.trustStoreType", "JKS");
            this.encryptionProperties.setProperty("javax.net.ssl.trustStore", jks.getPath());
            this.encryptionProperties.setProperty("javax.net.ssl.trustStorePassword", jks.getPassword());
            this.encryptionProperties.setProperty("oracle.net.ssl_client_authentication", "false");
            this.encryptionProperties.setProperty("oracle.net.ssl_cipher_suites", this.getConnection().getCipherSuites().trim());
            this.encryptionProperties.setProperty("oracle.net.ssl_server_dn_match", String.valueOf(this.getConnection().getVerifyConnection()));
         }
      } catch (StageException var5) {
         issues.add(context.createConfigIssue("ENCRYPTION", "hikariConfigBean.serverCertificatePem", Errors.JDBC_ORACLE_01, new Object[]{var5.getMessage()}));
      }

      Set blacklistedInUse = Sets.intersect(BLACKLISTED_PROPS, super.getDriverProperties().stringPropertyNames());
      if (!blacklistedInUse.isEmpty()) {
         issues.add(context.createConfigIssue("JDBC", "driverProperties", Errors.JDBC_ORACLE_00, new Object[]{blacklistedInUse}));
      }

      return issues;
   }

   protected void validatePem(String pem) {
      pem = pem.trim();
      if (pem.startsWith("-----BEGIN CERTIFICATE-----") && pem.endsWith("-----END CERTIFICATE-----")) {
         String b64 = pem.replace("-----BEGIN CERTIFICATE-----", "").replace("-----END CERTIFICATE-----", "");

         try {
            Base64.getMimeDecoder().decode(b64);
         } catch (Exception var4) {
            throw new StageException(com.streamsets.datacollector.security.Errors.SECURITY_001, new Object[]{var4});
         }
      } else {
         throw new StageException(Errors.JDBC_ORACLE_02, new Object[0]);
      }
   }

   public String getConnectionStringTemplate() {
      return "jdbc:oracle:thin:@(DESCRIPTION=(ADDRESS_LIST=(ADDRESS=(PROTOCOL=".concat(this.getConnection().getProtocol()).concat(") (HOST=%s) (PORT=%d))) %s");
   }

   public Set getPatterns() {
      List listOfPatterns = new ArrayList();
      Iterator var2 = BasicConnectionString.getAllRegex().iterator();

      while(var2.hasNext()) {
         String pattern = (String)var2.next();
         listOfPatterns.add(new BasicConnectionString.Pattern(String.format("%s(%s)\\) \\(PORT\\=(\\d+)\\)\\)\\) ((.*)(\\)))*", String.format("jdbc\\:oracle\\:thin\\:\\@\\(DESCRIPTION\\=\\(ADDRESS_LIST\\=\\(ADDRESS\\=\\(PROTOCOL\\=%s\\) \\(HOST\\=", this.getConnection().getProtocol()), pattern), 1, null, 5, 0, 6));
      }

      return ImmutableSet.copyOf(listOfPatterns);
   }

   public String getConnectionString() {
      return this.getConnection().getConnectionString();
   }

   public DatabaseVendor getVendor() {
      return DatabaseVendor.ORACLE;
   }

   public CredentialValue getUsername() {
      return this.getConnection().getUsername();
   }

   public CredentialValue getPassword() {
      return this.getConnection().getPassword();
   }

   public String getServiceName() {
      return this.getConnection().getServiceName();
   }

   public boolean useCredentials() {
      return this.getConnection().useCredentials();
   }
}
