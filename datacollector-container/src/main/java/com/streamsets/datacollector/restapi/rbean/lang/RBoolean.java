package com.streamsets.datacollector.restapi.rbean.lang;

public class RBoolean extends RValue<RBoolean, Boolean> {
   public RBoolean() {
      super(Type.RBOOLEAN);
   }

   public RBoolean(Boolean value) {
      super(Type.RBOOLEAN, value);
   }

   public RBoolean(boolean value) {
      this();
      this.setValue(value);
   }
}
