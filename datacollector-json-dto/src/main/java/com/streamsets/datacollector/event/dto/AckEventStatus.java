package com.streamsets.datacollector.event.dto;

public enum AckEventStatus {
   SUCCESS,
   ERROR,
   IGNORE;

   // $FF: synthetic method
   private static AckEventStatus[] $values() {
      return new AckEventStatus[]{SUCCESS, ERROR, IGNORE};
   }
}
