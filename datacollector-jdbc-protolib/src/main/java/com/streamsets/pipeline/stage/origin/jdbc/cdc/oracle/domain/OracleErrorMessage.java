package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain;

public enum OracleErrorMessage {
   ORA_00942("ORA-00942", "table or view does not exist", null, null, 942),
   ORA_01013("ORA-01013", "user requested cancel of current operation", null, null, 1013),
   ORA_01289("ORA-01289", "cannot add duplicate logfile string", "The logfile specified has already been added to the list of logfiles.", "Specify a different logfile.", 1289),
   ORA_01291("ORA-01291", "missing log file", "Not all log files corresponding to the time or SCN range specified had been added to the LogMiner session.", "Check the system.logmnr_log$ table for Logical Standby or Downstream Capture, or v$logmnr_logs view for adhoc query to determine the missing SCN range, and add the relevant log files.", 1291),
   ORA_01306("ORA-01306", "dbms_logmnr.start_logmnr() must be invoked before selecting from v$logmnr_contents", "Cause: A select was issued from v$logmnr_contents without first invoking the dbms_logmnr.start_logmnr() procedure.", "Invoke the dbms_logmnr.start_logmnr() procedure before issuing a select from the v$logmnr_contents view.", 1306);

   private final String id;
   private final String message;
   private final String cause;
   private final String action;
   private final int code;

   private OracleErrorMessage(String id, String message, String cause, String action, int code) {
      this.id = id;
      this.message = message;
      this.cause = cause;
      this.action = action;
      this.code = code;
   }

   public String getId() {
      return this.id;
   }

   public String getMessage() {
      return this.message;
   }

   public String getCause() {
      return this.cause;
   }

   public String getAction() {
      return this.action;
   }

   public int getCode() {
      return this.code;
   }

   // $FF: synthetic method
   private static OracleErrorMessage[] $values() {
      return new OracleErrorMessage[]{ORA_00942, ORA_01013, ORA_01289, ORA_01291, ORA_01306};
   }
}
