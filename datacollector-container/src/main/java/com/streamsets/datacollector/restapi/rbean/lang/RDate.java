package com.streamsets.datacollector.restapi.rbean.lang;

public class RDate extends RValue<RDate, Long> {
   public RDate() {
      super(Type.RDATE);
   }

   public RDate(Long value) {
      super(Type.RDATE, value);
   }
}
