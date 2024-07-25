package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.errordetailsretriever.GenericSQLErrorCodeRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.PostgreSQLErrorCodeRetriever;
import com.streamsets.pipeline.lib.jdbc.connection.PostgresConnection;
import com.streamsets.pipeline.lib.jdbc.connection.common.AbstractJdbcConnection;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;
import org.postgresql.util.PSQLException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PostgresHikariPoolConfigBean extends AbstractJdbcHikariPoolConfigBean {
   private static final Logger LOG = LoggerFactory.getLogger(PostgresHikariPoolConfigBean.class);
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.MODEL,
      label = "SSL Mode",
      defaultValue = "REQUIRED",
      description = "SSL mode used to connect to the server",
      displayPosition = 20,
      group = "ENCRYPTION",
      triggeredByValue = {"true"}
   )
   @ValueChooserModel(PostgresSSLModeChooserValues.class)
   public PostgresSSLMode sslMode;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      label = "Server Certificate PEM",
      description = "Contents of the server certificate in PEM format used to verify the server certificate",
      displayPosition = 30,
      group = "ENCRYPTION",
      dependsOn = "sslMode",
      triggeredByValue = {"VERIFY_CA", "VERIFY_FULL"}
   )
   public String serverPem;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      label = "CA Certificate PEM",
      description = "Contents of the CA certificate in PEM format used to verify the server certificate",
      displayPosition = 40,
      group = "ENCRYPTION",
      dependsOn = "sslMode",
      triggeredByValue = {"VERIFY_CA", "VERIFY_FULL"}
   )
   public String caPem;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_POSTGRES",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "#0",
      displayPosition = -500
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection;
   @ConfigDefBean(
      groups = {"JDBC", "CREDENTIALS"},
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public PostgresConnection connection;

   public PostgresHikariPoolConfigBean() {
      this.sslMode = PostgresSSLMode.REQUIRED;
      this.serverPem = "";
      this.caPem = "";
      this.connectionSelection = "MANUAL";
   }

   protected AbstractJdbcConnection getConnection() {
      return this.connection;
   }

   public Connection getConnection(String url, Properties properties) {
      try {
         Connection connection = super.getConnection(url, properties);
         return connection;
      } catch (PSQLException var7) {
         ErrorCode errorCode = PostgreSQLErrorCodeRetriever.getInstance().getErrorCodeFromSQLException(var7, this);
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var7);
         LOG.error(ErrorLogFormatter.formatException(errorCode, var7, new Object[]{errorInformation}));
         throw new StageException(errorCode, new Object[]{errorInformation, var7});
      } catch (SQLException var8) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var8);
         ErrorCode errorCode = GenericSQLErrorCodeRetriever.getInstance().getErrorCodeFromException(var8);
         LOG.error(ErrorLogFormatter.formatException(errorCode, var8, new Object[]{errorInformation}));
         throw new StageException(errorCode, new Object[]{var8, errorInformation});
      }
   }
}
