package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.error;

public class OracleCDCUnrecoverableException extends OracleCDCException {
   public OracleCDCUnrecoverableException(Throwable cause) {
      super(cause);
   }

   public OracleCDCUnrecoverableException(String message, Throwable cause) {
      super(message, cause);
   }
}
