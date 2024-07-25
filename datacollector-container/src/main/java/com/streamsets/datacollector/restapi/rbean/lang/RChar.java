package com.streamsets.datacollector.restapi.rbean.lang;

public class RChar extends RValue<RChar, Character> {
   public RChar() {
      super(Type.RCHAR);
   }

   public RChar(Character character) {
      super(Type.RCHAR, character);
   }
}
