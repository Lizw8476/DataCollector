package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.errordetailsretriever.GenericSQLErrorCodeRetriever;
import com.streamsets.pipeline.lib.jdbc.connection.SQLServerConnection;
import com.streamsets.pipeline.lib.jdbc.connection.common.AbstractJdbcConnection;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SQLServerHikariPoolConfigBean extends AbstractJdbcHikariPoolConfigBean {
   private static final Logger LOG = LoggerFactory.getLogger(SQLServerHikariPoolConfigBean.class);
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_SQLSERVER",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "#0",
      displayPosition = -500
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      groups = {"JDBC", "CREDENTIALS"},
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public SQLServerConnection connection;

   protected AbstractJdbcConnection getConnection() {
      return this.connection;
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
