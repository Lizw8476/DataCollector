package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum OracleCDCSourceMessage implements ErrorCode {
   ORACLE_CDC_RECOVERABLE_EXCEPTION_MESSAGE("Unexpected recoverable exception gathering records from LogMiner."),
   ORACLE_CDC_UNRECOVERABLE_EXCEPTION_MESSAGE("Unexpected unrecoverable exception gathering records from LogMiner."),
   SQL_RECOVERABLE_EXCEPTION_MESSAGE("Unexpected SQL recoverable exception gathering records from LogMiner."),
   SQL_RECOVERABLE_EXCEPTION_ON_CLOSE_MESSAGE("Unexpected SQL recoverable exception closing LogMiner session."),
   SQL_EXCEPTION_MESSAGE("Unexpected exception gathering records from LogMiner."),
   STAGE_EXCEPTION_MESSAGE("Unexpected stage exception gathering records from LogMiner."),
   INTERRUPTED_EXCEPTION_MESSAGE("Interrupted exception gathering records from LogMiner."),
   EXCEPTION_MESSAGE("Unexpected exception gathering records from LogMiner.");

   private String message;

   private OracleCDCSourceMessage(String message) {
      this.message = message;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.message;
   }

   // $FF: synthetic method
   private static OracleCDCSourceMessage[] $values() {
      return new OracleCDCSourceMessage[]{ORACLE_CDC_RECOVERABLE_EXCEPTION_MESSAGE, ORACLE_CDC_UNRECOVERABLE_EXCEPTION_MESSAGE, SQL_RECOVERABLE_EXCEPTION_MESSAGE, SQL_RECOVERABLE_EXCEPTION_ON_CLOSE_MESSAGE, SQL_EXCEPTION_MESSAGE, STAGE_EXCEPTION_MESSAGE, INTERRUPTED_EXCEPTION_MESSAGE, EXCEPTION_MESSAGE};
   }
}
