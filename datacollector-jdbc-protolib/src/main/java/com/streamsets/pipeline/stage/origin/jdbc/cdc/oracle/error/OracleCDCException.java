package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.error;

public class OracleCDCException extends Exception {
   public OracleCDCException(Throwable cause) {
      super(cause);
   }

   public OracleCDCException(String message, Throwable cause) {
      super(message, cause);
   }
}
