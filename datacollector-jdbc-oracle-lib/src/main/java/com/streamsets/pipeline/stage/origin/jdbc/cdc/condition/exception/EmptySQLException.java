package com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;

public class EmptySQLException extends SQLParseException {
   public EmptySQLException(String statement, String operation) {
      super(OracleCDCOriginError.ORACLE_CDC_1068, statement, operation);
   }
}
