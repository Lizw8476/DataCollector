package com.streamsets.datacollector.restapi.rbean.lang;

public class RLong extends RValue<RLong, Long> {
   public RLong() {
      super(Type.RLONG);
   }

   public RLong(Long value) {
      super(Type.RLONG, value);
   }
}
