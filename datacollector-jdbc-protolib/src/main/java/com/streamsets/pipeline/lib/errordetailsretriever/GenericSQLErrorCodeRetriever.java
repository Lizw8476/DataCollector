package com.streamsets.pipeline.lib.errordetailsretriever;

import com.microsoft.sqlserver.jdbc.SQLServerException;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcInitErrors;
import com.streamsets.pipeline.lib.jdbc.PostgresHikariPoolConfigBean;
import java.sql.SQLException;
import java.sql.SQLSyntaxErrorException;
import software.aws.rds.jdbc.postgresql.shading.org.postgresql.util.PSQLException;

public class GenericSQLErrorCodeRetriever implements ErrorCodeRetriever {
   private static final ErrorCode DEFAULT_EXCEPTION_ERROR_CODE;
   private static final ErrorCode DEFAULT_CONNECTION_EXCEPTION_ERROR_CODE;
   private static final GenericSQLErrorCodeRetriever genericSQLErrorCodeRetriever;

   private GenericSQLErrorCodeRetriever() {
   }

   public static GenericSQLErrorCodeRetriever getInstance() {
      return genericSQLErrorCodeRetriever;
   }

   public ErrorCode getErrorCodeFromException(Exception exception) {
      ErrorCode errorCode;
      try {
         throw exception;
      } catch (PSQLException | org.postgresql.util.PSQLException var4) {
         errorCode = PostgreSQLErrorCodeRetriever.getInstance().getErrorCodeFromSQLException((SQLException)exception, null);
      } catch (SQLServerException var5) {
         errorCode = SQLServerErrorCodeRetriever.getInstance().getErrorCodeFromSQLException((SQLServerException)exception);
      } catch (SQLException var6) {
         if (OracleErrorCodeRetriever.isOracleException((SQLException)exception)) {
            errorCode = OracleErrorCodeRetriever.getInstance().getErrorCodeFromSQLException((SQLException)exception);
         } else {
            errorCode = this.getErrorCodeFromGenericSQLException((SQLException)exception);
         }
      } catch (Exception var7) {
         errorCode = this.getDefaultErrorCode();
      }

      return errorCode;
   }

   protected ErrorCode getErrorCodeFromGenericSQLException(SQLException exception) {
      String sqlCode = exception.getSQLState();
      ErrorCode errorCode = this.getDefaultErrorCode();
      if (sqlCode != null && sqlCode.length() == 5) {
         switch (sqlCode.substring(0, 2)) {
            case "28":
               errorCode = JdbcInitErrors.JDBC_INIT_48;
               break;
            case "08":
               errorCode = this.getErrorCodeFromConnectionException(exception);
               break;
            case "2E":
            case "3D":
               errorCode = JdbcInitErrors.JDBC_INIT_54;
               break;
            case "3F":
               errorCode = JdbcInitErrors.JDBC_INIT_55;
               break;
            case "42":
               if (exception instanceof SQLSyntaxErrorException) {
                  errorCode = JdbcErrors.JDBC_109;
                  break;
               }
            case "23":
               errorCode = JdbcErrors.JDBC_110;
               break;
            case "0F":
               errorCode = JdbcErrors.JDBC_111;
               break;
            case "O2":
               errorCode = JdbcErrors.JDBC_112;
               break;
            case "07":
               errorCode = JdbcErrors.JDBC_113;
               break;
            case "0N":
               errorCode = JdbcErrors.JDBC_114;
               break;
            case "38":
            case "39":
            case "46":
               errorCode = JdbcErrors.JDBC_115;
               break;
            case "30":
               errorCode = JdbcErrors.JDBC_116;
               break;
            case "34":
               errorCode = JdbcErrors.JDBC_117;
               break;
            case "36":
               errorCode = JdbcErrors.JDBC_118;
               break;
            case "99":
               if (exception.getMessage().contains("Invalid Oracle URL specified")) {
                  errorCode = JdbcInitErrors.JDBC_INIT_57;
               }
         }
      }

      return (ErrorCode)errorCode;
   }

   protected ErrorCode getErrorCodeFromConnectionException(SQLException exception) {
      ErrorCode errorCode = this.getDefaultConnectionErrorCode();
      String sqlState = exception.getSQLState();
      if (sqlState != null) {
         switch (sqlState) {
            case "08001":
               errorCode = JdbcInitErrors.JDBC_INIT_50;
               break;
            case "08002":
               errorCode = JdbcInitErrors.JDBC_INIT_53;
               break;
            case "08003":
               errorCode = JdbcInitErrors.JDBC_INIT_52;
               break;
            case "08004":
               errorCode = JdbcInitErrors.JDBC_INIT_49;
               break;
            case "08006":
               errorCode = JdbcErrors.JDBC_12;
               break;
            case "08007":
               errorCode = JdbcErrors.JDBC_13;
               break;
            case "08S01":
               errorCode = JdbcInitErrors.JDBC_INIT_56;
         }
      }

      return (ErrorCode)errorCode;
   }

   public ErrorCode getDefaultErrorCode() {
      return DEFAULT_EXCEPTION_ERROR_CODE;
   }

   public ErrorCode getDefaultConnectionErrorCode() {
      return DEFAULT_CONNECTION_EXCEPTION_ERROR_CODE;
   }

   static {
      DEFAULT_EXCEPTION_ERROR_CODE = JdbcErrors.JDBC_66;
      DEFAULT_CONNECTION_EXCEPTION_ERROR_CODE = JdbcErrors.JDBC_00;
      genericSQLErrorCodeRetriever = new GenericSQLErrorCodeRetriever();
   }
}
