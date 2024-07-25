package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.errordetailsretriever.GenericSQLErrorCodeRetriever;
import com.streamsets.pipeline.lib.jdbc.multithread.DatabaseVendor;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SimpleBrandedHikariPoolConfigBean extends BrandedHikariPoolConfigBean {
   private static final Logger LOG = LoggerFactory.getLogger(SimpleBrandedHikariPoolConfigBean.class);
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      label = "JDBC Connection String",
      displayPosition = 10,
      group = "JDBC"
   )
   public String connectionString = "";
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

   public String getConnectionString() {
      return this.connectionString;
   }

   public DatabaseVendor getVendor() {
      return DatabaseVendor.forUrl(this.connectionString);
   }

   public CredentialValue getUsername() {
      return this.username;
   }

   public CredentialValue getPassword() {
      return this.password;
   }

   public boolean useCredentials() {
      return this.useCredentials;
   }

   public Connection getConnection(String url, Properties properties) {
      try {
         Connection connection = super.getConnection(url, properties);
         return connection;
      } catch (SQLException var7) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var7);
         ErrorCode errorCode = GenericSQLErrorCodeRetriever.getInstance().getErrorCodeFromException(var7);
         LOG.error(ErrorLogFormatter.formatException(errorCode, var7, new Object[]{errorInformation}));
         throw new StageException(errorCode, new Object[]{var7, errorInformation});
      }
   }
}
