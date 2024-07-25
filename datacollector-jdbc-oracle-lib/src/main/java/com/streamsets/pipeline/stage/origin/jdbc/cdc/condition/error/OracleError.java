package com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error;

public enum OracleError {
   NONE(null, -1, null, null),
   ORA_01289("ORA-01289", 1289, "Cannot add duplicate logfile string.", "The logfile specified has already been added to the list of logfiles."),
   ORA_01307("ORA-01307", 1307, "No LogMiner session is currently active.", "A select was issued from v$logmnr_contents without first invoking the dbms_logmnr.start_logmnr() procedure. Otherwise, dbms_logmnr.end_logmnr() was called without a prior call to dbms_logmnr.start_logmnr() or dbms_logmnr.add_logfile()."),
   ORA_08186("ORA-08186", 8186, "Invalid timestamp specified", "Invalid timestamp specified");

   private final String code;
   private final int number;
   private final String message;
   private final String cause;

   private OracleError(String code, int number, String message, String cause) {
      this.code = code;
      this.number = number;
      this.message = message;
      this.cause = cause;
   }

   public String getCode() {
      return this.code;
   }

   public int getNumber() {
      return this.number;
   }

   public String getMessage() {
      return this.message;
   }

   public String getCause() {
      return this.cause;
   }

   // $FF: synthetic method
   private static OracleError[] $values() {
      return new OracleError[]{NONE, ORA_01289, ORA_01307, ORA_08186};
   }
}
