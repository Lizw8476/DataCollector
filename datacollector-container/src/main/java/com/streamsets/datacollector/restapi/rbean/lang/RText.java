package com.streamsets.datacollector.restapi.rbean.lang;

public class RText extends RValue<RText, String> {
   public RText() {
      super(Type.RTEXT);
   }

   public RText(String value) {
      super(Type.RTEXT, value);
   }
}
