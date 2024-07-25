package com.streamsets.pipeline.lib.errordetailsretriever;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.lib.jdbc.JdbcInitErrors;
import com.streamsets.pipeline.lib.jdbc.PostgresHikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.PostgresSSLMode;
import com.streamsets.pipeline.lib.jdbc.PostgresqlErrors;
import java.sql.SQLException;
import software.aws.rds.jdbc.postgresql.shading.org.postgresql.util.PSQLException;

public class PostgreSQLErrorCodeRetriever implements ErrorCodeRetriever {
   private static final String SSL_NOT_SUPPORTED = "The server does not support SSL";
   private static final PostgreSQLErrorCodeRetriever postgreSQLErrorCodeRetriever = new PostgreSQLErrorCodeRetriever();

   private PostgreSQLErrorCodeRetriever() {
   }

   public static PostgreSQLErrorCodeRetriever getInstance() {
      return postgreSQLErrorCodeRetriever;
   }

   public ErrorCode getErrorCodeFromException(Exception exception) {
      ErrorCode errorCode;
      try {
         throw exception;
      } catch (PSQLException | org.postgresql.util.PSQLException var4) {
         errorCode = this.getErrorCodeFromSQLException((SQLException)exception, null);
      } catch (SQLException var5) {
         errorCode = GenericSQLErrorCodeRetriever.getInstance().getErrorCodeFromGenericSQLException((SQLException)exception);
      } catch (Exception var6) {
         errorCode = this.getDefaultErrorCode();
      }

      return errorCode;
   }

   public ErrorCode getErrorCodeFromSQLException(SQLException exception, PostgresHikariPoolConfigBean config) {
      String sqlCode = exception.getSQLState();
      ErrorCode errorCode;
      if (sqlCode != null && sqlCode.length() == 5 && sqlCode.startsWith("08")) {
         errorCode = this.getErrorCodeFromConnectionException(exception, config);
      } else {
         errorCode = GenericSQLErrorCodeRetriever.getInstance().getErrorCodeFromGenericSQLException(exception);
      }

      return errorCode;
   }

   private ErrorCode getErrorCodeFromConnectionException(SQLException exception, PostgresHikariPoolConfigBean config) {
      Object errorCode;
      if (exception.getSQLState().equals("08004") && exception.getMessage().contains("The server does not support SSL")) {
         errorCode = config != null && config.sslMode.equals(PostgresSSLMode.DISABLED) ? JdbcInitErrors.JDBC_INIT_49 : PostgresqlErrors.POSTGRES_INIT_10;
      } else {
         errorCode = GenericSQLErrorCodeRetriever.getInstance().getErrorCodeFromConnectionException(exception);
      }

      return (ErrorCode)errorCode;
   }

   public ErrorCode getDefaultErrorCode() {
      return GenericSQLErrorCodeRetriever.getInstance().getDefaultErrorCode();
   }

   public ErrorCode getDefaultConnectionErrorCode() {
      return GenericSQLErrorCodeRetriever.getInstance().getDefaultConnectionErrorCode();
   }
}
