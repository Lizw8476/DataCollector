package com.streamsets.datacollector.event.json;

public class PipelineStopAndDeleteEventJson extends PipelineBaseEventJson {
   private long forceTimeoutMillis = 120000L;

   public void setForceTimeoutMillis(long forceTimeoutMillis) {
      this.forceTimeoutMillis = forceTimeoutMillis;
   }

   public long getForceTimeoutMillis() {
      return this.forceTimeoutMillis;
   }
}
