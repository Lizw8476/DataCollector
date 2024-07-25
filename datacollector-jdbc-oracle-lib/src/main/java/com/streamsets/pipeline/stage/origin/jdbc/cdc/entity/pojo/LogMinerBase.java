package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo;

public class LogMinerBase {
   private LogMinerMark sessionLogMinerMark;
   private LogMinerMark pendingLogMinerMark;
   private LogMinerMark currentLogMinerMark;

   public LogMinerMark getSessionLogMinerMark() {
      return this.sessionLogMinerMark;
   }

   public void setSessionLogMinerMark(LogMinerMark sessionLogMinerMark) {
      this.sessionLogMinerMark = sessionLogMinerMark;
   }

   public LogMinerMark getPendingLogMinerMark() {
      return this.pendingLogMinerMark;
   }

   public void setPendingLogMinerMark(LogMinerMark pendingLogMinerMark) {
      this.pendingLogMinerMark = pendingLogMinerMark;
   }

   public LogMinerMark getCurrentLogMinerMark() {
      return this.currentLogMinerMark;
   }

   public void setCurrentLogMinerMark(LogMinerMark currentLogMinerMark) {
      this.currentLogMinerMark = currentLogMinerMark;
   }
}
