package com.streamsets.pipeline.lib.errordetailsretriever;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.stage.destination.DatabricksErrors;
import java.sql.SQLException;
import java.util.regex.Pattern;

public class DatabricksErrorCodeRetriever implements ErrorCodeRetriever {
   private static final ErrorCode DEFAULT_CONNECTION_EXCEPTION_ERROR_CODE;
   private static final String INVALID_JDBC_URL_ERROR_MESSAGE = "Driver (.)+ claims to not accept jdbcUrl(.)*";
   private static final Pattern INVALID_JDBC_URL_PATTERN;
   private static final String FORBIDDEN_ACCESS_ERROR_MESSAGE = "Failed to initialize pool:(.)+Communication link failure. Failed to connect to server. Reason: HTTP Response code: 403(.)*";
   private static final Pattern FORBIDDEN_ACCESS_PATTERN;
   private static final String HOST_NOT_FOUND_ERROR_MESSAGE = "(.)*Host (.)+ cannot be resolved through DnsResolver(.)*";
   private static final Pattern HOST_NOT_FOUND_PATTERN;
   private static final DatabricksErrorCodeRetriever databricksErrorCodeRetriever;

   private DatabricksErrorCodeRetriever() {
   }

   public static DatabricksErrorCodeRetriever getInstance() {
      return databricksErrorCodeRetriever;
   }

   public ErrorCode getErrorCodeFromException(Exception exception) {
      ErrorCode errorCode = null;
      String errorInformation = ErrorInformationRetriever.retrieveErrorCause(exception);
      if (INVALID_JDBC_URL_PATTERN.matcher(errorInformation).matches()) {
         errorCode = DatabricksErrors.DELTA_LAKE_52;
      } else if (FORBIDDEN_ACCESS_PATTERN.matcher(errorInformation).matches()) {
         errorCode = DatabricksErrors.DELTA_LAKE_53;
      } else if (HOST_NOT_FOUND_PATTERN.matcher(errorInformation).matches()) {
         errorCode = DatabricksErrors.DELTA_LAKE_54;
      }

      if (errorCode == null) {
         try {
            throw exception;
         } catch (SQLException var5) {
            errorCode = GenericSQLErrorCodeRetriever.getInstance().getErrorCodeFromGenericSQLException((SQLException)exception);
            if (errorCode.equals(GenericSQLErrorCodeRetriever.getInstance().getDefaultErrorCode()) || errorCode.equals(GenericSQLErrorCodeRetriever.getInstance().getDefaultConnectionErrorCode())) {
               errorCode = DEFAULT_CONNECTION_EXCEPTION_ERROR_CODE;
            }
         } catch (Exception var6) {
            errorCode = this.getDefaultErrorCode();
         }
      }

      return (ErrorCode)errorCode;
   }

   public ErrorCode getDefaultErrorCode() {
      return this.getDefaultConnectionErrorCode();
   }

   public ErrorCode getDefaultConnectionErrorCode() {
      return DEFAULT_CONNECTION_EXCEPTION_ERROR_CODE;
   }

   static {
      DEFAULT_CONNECTION_EXCEPTION_ERROR_CODE = DatabricksErrors.DELTA_LAKE_01;
      INVALID_JDBC_URL_PATTERN = Pattern.compile("Driver (.)+ claims to not accept jdbcUrl(.)*");
      FORBIDDEN_ACCESS_PATTERN = Pattern.compile("Failed to initialize pool:(.)+Communication link failure. Failed to connect to server. Reason: HTTP Response code: 403(.)*");
      HOST_NOT_FOUND_PATTERN = Pattern.compile("(.)*Host (.)+ cannot be resolved through DnsResolver(.)*");
      databricksErrorCodeRetriever = new DatabricksErrorCodeRetriever();
   }
}
