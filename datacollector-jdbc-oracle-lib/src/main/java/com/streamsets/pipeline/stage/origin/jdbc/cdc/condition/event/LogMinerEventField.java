package com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.event;

public enum LogMinerEventField {
   START_DATE("startDate"),
   REQUIRED_START_DATE("requiredStartDate"),
   END_DATE("endDate"),
   START_CHANGE("startChange"),
   REQUIRED_START_CHANGE("requiredStartChange"),
   END_CHANGE("endChange"),
   OPTIONS("options"),
   INFO("info"),
   STATUS("status"),
   CONTAINER("container"),
   LOG_FILES("/logFiles");

   private final String label;

   private LogMinerEventField(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static LogMinerEventField[] $values() {
      return new LogMinerEventField[]{START_DATE, REQUIRED_START_DATE, END_DATE, START_CHANGE, REQUIRED_START_CHANGE, END_CHANGE, OPTIONS, INFO, STATUS, CONTAINER, LOG_FILES};
   }
}
