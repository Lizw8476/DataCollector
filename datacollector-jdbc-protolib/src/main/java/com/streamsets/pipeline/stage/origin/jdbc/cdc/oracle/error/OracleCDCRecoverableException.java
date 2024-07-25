package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.error;

public class OracleCDCRecoverableException extends OracleCDCException {
   public OracleCDCRecoverableException(Throwable cause) {
      super(cause);
   }

   public OracleCDCRecoverableException(String message, Throwable cause) {
      super(message, cause);
   }
}
