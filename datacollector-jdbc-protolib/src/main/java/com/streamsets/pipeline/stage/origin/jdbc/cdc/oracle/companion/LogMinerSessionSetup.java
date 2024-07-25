package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion;

public class LogMinerSessionSetup {
   private boolean successful;
   private String sessionStart;
   private String sessionEnd;

   public boolean isSuccessful() {
      return this.successful;
   }

   public void setSuccessful(boolean successful) {
      this.successful = successful;
   }

   public String getSessionStart() {
      return this.sessionStart;
   }

   public void setSessionStart(String sessionStart) {
      this.sessionStart = sessionStart;
   }

   public String getSessionEnd() {
      return this.sessionEnd;
   }

   public void setSessionEnd(String sessionEnd) {
      this.sessionEnd = sessionEnd;
   }
}
