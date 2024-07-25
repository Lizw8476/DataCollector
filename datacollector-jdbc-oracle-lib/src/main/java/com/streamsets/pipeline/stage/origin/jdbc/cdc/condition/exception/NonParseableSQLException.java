package com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;

public class NonParseableSQLException extends SQLParseException {
   public NonParseableSQLException(String statement, String operation) {
      super(OracleCDCOriginError.ORACLE_CDC_1070, statement, operation);
   }
}
