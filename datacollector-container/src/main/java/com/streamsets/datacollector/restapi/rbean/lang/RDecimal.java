package com.streamsets.datacollector.restapi.rbean.lang;

import java.math.BigDecimal;

public class RDecimal extends RValue<RDecimal, BigDecimal> {
   public RDecimal() {
      super(Type.RDECIMAL);
   }

   public RDecimal(BigDecimal value) {
      super(Type.RDECIMAL, value);
   }
}
