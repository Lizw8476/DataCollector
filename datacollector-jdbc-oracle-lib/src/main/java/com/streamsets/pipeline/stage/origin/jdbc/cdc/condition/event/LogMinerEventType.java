package com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.event;

public enum LogMinerEventType {
   STARTED("logminer-session-start");

   private final String label;

   private LogMinerEventType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static LogMinerEventType[] $values() {
      return new LogMinerEventType[]{STARTED};
   }
}
