package com.streamsets.datacollector.restapi.rbean.rest;

import com.fasterxml.jackson.annotation.JsonIgnore;

public class ErrorRestResponse extends AbstractRestResponse<Void, ErrorRestResponse> {
   public static final String TYPE = "ERROR";

   public ErrorRestResponse() {
      super("ERROR");
   }

   @JsonIgnore
   public Void getData() {
      return null;
   }

   public ErrorRestResponse setData(Void data) {
      throw new UnsupportedOperationException();
   }
}
