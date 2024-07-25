package com.streamsets.datacollector.restapi.rbean.rest;

public class OkRestResponse<R> extends AbstractRestResponse<R, OkRestResponse<R>> {
   public static final String TYPE = "DATA";

   public OkRestResponse() {
      super("DATA");
   }
}
