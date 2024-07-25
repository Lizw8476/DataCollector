package com.streamsets.datacollector.restapi.rbean.lang;

public class RDouble extends RValue<RDouble, Double> {
   public RDouble() {
      super(Type.RDOUBLE);
   }

   public RDouble(Double value) {
      super(Type.RDOUBLE, value);
   }
}
