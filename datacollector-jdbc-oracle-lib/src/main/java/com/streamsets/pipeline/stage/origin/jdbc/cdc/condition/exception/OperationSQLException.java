package com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;

public class OperationSQLException extends SQLParseException {
   public OperationSQLException(String statement, String operation) {
      super(OracleCDCOriginError.ORACLE_CDC_1069, statement, operation);
   }
}
