package com.streamsets.datacollector.event.dto;

public class PipelineStopAndDeleteEvent extends PipelineBaseEvent {
   private long forceTimeoutMillis;

   public void setForceTimeoutMillis(long forceTimeoutMillis) {
      this.forceTimeoutMillis = forceTimeoutMillis;
   }

   public long getForceTimeoutMillis() {
      return this.forceTimeoutMillis;
   }
}
