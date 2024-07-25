package com.streamsets.pipeline.lib.errordetailsretriever;

import com.microsoft.sqlserver.jdbc.SQLServerException;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.lib.jdbc.JdbcInitErrors;
import com.streamsets.pipeline.lib.jdbc.SQLServerErrors;
import java.sql.SQLException;
import java.util.regex.Pattern;
import javax.net.ssl.SSLHandshakeException;

public class SQLServerErrorCodeRetriever implements ErrorCodeRetriever {
   private static final String INVALID_PORT_NUMBER_MESSAGE = "The port number (.)+ is not valid(.)*";
   private static final Pattern INVALID_PORT_NUMBER_PATTERN = Pattern.compile("The port number (.)+ is not valid(.)*");
   private static final String USER_AUTHENTICATION_ERROR_MESSAGE = "Login failed for user";
   private static final String DB_NOT_FOUND_MESSAGE = "Cannot open database (.)+ requested by the login. The login failed(.)*";
   private static final Pattern DB_NOT_FOUND_PATTERN = Pattern.compile("Cannot open database (.)+ requested by the login. The login failed(.)*");
   private static final SQLServerErrorCodeRetriever sqlServerErrorCodeRetriever = new SQLServerErrorCodeRetriever();

   private SQLServerErrorCodeRetriever() {
   }

   public static SQLServerErrorCodeRetriever getInstance() {
      return sqlServerErrorCodeRetriever;
   }

   public ErrorCode getErrorCodeFromException(Exception exception) {
      ErrorCode errorCode;
      try {
         throw exception;
      } catch (SQLServerException var4) {
         errorCode = this.getErrorCodeFromSQLException((SQLServerException)exception);
      } catch (SQLException var5) {
         errorCode = GenericSQLErrorCodeRetriever.getInstance().getErrorCodeFromGenericSQLException((SQLException)exception);
      } catch (Exception var6) {
         errorCode = this.getDefaultErrorCode();
      }

      return errorCode;
   }

   public ErrorCode getErrorCodeFromSQLException(SQLServerException exception) {
      String errorInformation = ErrorInformationRetriever.retrieveErrorCause(exception);
      Object errorCode;
      if (exception.getCause() != null && exception.getCause().getClass().equals(SSLHandshakeException.class)) {
         errorCode = SQLServerErrors.SQL_SERVER_INIT_00;
      } else if (INVALID_PORT_NUMBER_PATTERN.matcher(errorInformation).matches()) {
         errorCode = SQLServerErrors.SQL_SERVER_INIT_06;
      } else if (errorInformation.contains("Login failed for user")) {
         errorCode = JdbcInitErrors.JDBC_INIT_48;
      } else if (DB_NOT_FOUND_PATTERN.matcher(errorInformation).matches()) {
         errorCode = JdbcInitErrors.JDBC_INIT_56;
      } else {
         errorCode = GenericSQLErrorCodeRetriever.getInstance().getErrorCodeFromGenericSQLException(exception);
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
