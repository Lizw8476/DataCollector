package com.streamsets.datacollector.restapi.rbean.lang;

public class RTime extends RValue<RTime, Long> {
   public RTime() {
      super(Type.RTIME);
   }

   public RTime(Long value) {
      super(Type.RTIME, value);
   }
}
