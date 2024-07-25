package com.streamsets.datacollector.event.json;

public class PingFrequencyAdjustmentEventJson implements EventJson {
   private long pingFrequency;

   public long getPingFrequency() {
      return this.pingFrequency;
   }

   public void setPingFrequency(long pingFrequency) {
      this.pingFrequency = pingFrequency;
   }
}
