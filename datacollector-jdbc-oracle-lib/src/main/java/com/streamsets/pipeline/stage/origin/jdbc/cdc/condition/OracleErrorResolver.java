package com.streamsets.pipeline.stage.origin.jdbc.cdc.condition;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleError;
import java.sql.SQLException;
import org.jdbi.v3.core.JdbiException;

public class OracleErrorResolver {
   public static int getOracleErrorNumber(SQLException exception) {
      return exception.getErrorCode();
   }

   public static int getOracleErrorNumber(Throwable throwable) {
      int errorNumber = OracleError.NONE.getNumber();
      if (throwable instanceof JdbiException && throwable.getCause() instanceof SQLException) {
         errorNumber = ((SQLException)throwable.getCause()).getErrorCode();
      } else if (throwable instanceof SQLException) {
         errorNumber = ((SQLException)throwable).getErrorCode();
      }

      return errorNumber;
   }
}
