package com.streamsets.datacollector.event.dto;

import java.util.UUID;

public class PingFrequencyAdjustmentEvent implements Event {
   private long pingFrequency;

   public PingFrequencyAdjustmentEvent() {
   }

   public PingFrequencyAdjustmentEvent(UUID uuid, long pingFrequency) {
      this.pingFrequency = pingFrequency;
   }

   public void setPingFrequency(long pingFrequency) {
      this.pingFrequency = pingFrequency;
   }

   public long getPingFrequency() {
      return this.pingFrequency;
   }
}
