package com.streamsets.pipeline.lib.errordetailsretriever;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.lib.jdbc.JdbcInitErrors;
import java.sql.SQLException;

public class OracleErrorCodeRetriever implements ErrorCodeRetriever {
   private static final String ORACLE_ERROR_CODE_PREFIX = "ORA-";
   private static final char ORACLE_ERROR_CODE_SEPARATOR = ':';
   public static final String INVALID_CONNECTION_STRING_MESSAGE = "Invalid Oracle URL specified";
   private static final String INVALID_CREDENTIALS_CODE = "ORA-01017";
   private static final int CHAR_NOT_FOUND_INDEX = -1;
   private static final OracleErrorCodeRetriever oracleErrorCodeRetriever = new OracleErrorCodeRetriever();

   private OracleErrorCodeRetriever() {
   }

   public static OracleErrorCodeRetriever getInstance() {
      return oracleErrorCodeRetriever;
   }

   public ErrorCode getErrorCodeFromException(Exception exception) {
      ErrorCode errorCode;
      try {
         throw exception;
      } catch (SQLException var4) {
         errorCode = this.getErrorCodeFromSQLException((SQLException)exception);
      } catch (Exception var5) {
         errorCode = this.getDefaultErrorCode();
      }

      return errorCode;
   }

   public ErrorCode getErrorCodeFromSQLException(SQLException exception) {
      ErrorCode errorCode = null;
      String errorMessage = exception.getMessage();
      if (isOracleException(exception)) {
         int errorCodeSeparatorIndex = errorMessage.indexOf(58);
         if (errorCodeSeparatorIndex != -1) {
            String oracleErrorCode = errorMessage.substring(0, errorCodeSeparatorIndex);
            if (oracleErrorCode.equals("ORA-01017")) {
               errorCode = JdbcInitErrors.JDBC_INIT_48;
            }
         }
      }

      if (errorCode == null) {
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

   static boolean isOracleException(SQLException exception) {
      return exception.getMessage() != null && exception.getMessage().startsWith("ORA-");
   }
}
