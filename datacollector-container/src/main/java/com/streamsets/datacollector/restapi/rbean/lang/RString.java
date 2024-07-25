package com.streamsets.datacollector.restapi.rbean.lang;

public class RString extends RValue<RString, String> {
   private String alt;

   public RString() {
      super(Type.RSTRING);
   }

   public RString(String value) {
      super(Type.RSTRING, value);
   }

   public String getAlt() {
      return this.alt;
   }

   public RString setAlt(String alt) {
      this.alt = alt;
      return this;
   }
}
