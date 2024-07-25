package com.streamsets.datacollector.restapi.rbean.lang;

public class REnum<E extends Enum> extends RValue<REnum<E>, E> {
   public REnum() {
      super(Type.RENUM);
   }

   public REnum(E value) {
      super(Type.RENUM, value);
   }

   public String getEnumClass() {
      return (getValue() == null) ? null : getValue().getClass().getName();
   }

}
