package com.streamsets.datacollector.restapi.rbean.lang;

public class RDatetime extends RValue<RDatetime, Long> {
   public RDatetime() {
      super(Type.RDATETIME);
   }

   public RDatetime(Long value) {
      super(Type.RDATETIME, value);
   }
}
