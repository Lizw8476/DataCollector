package com.streamsets.datacollector.publicrestapi;

import javax.annotation.security.PermitAll;
import javax.ws.rs.GET;
import javax.ws.rs.Path;

@Path("/ping")
@PermitAll
public class PublicRestAPI {
   @GET
   public String ping() {
      return "pong" + System.lineSeparator();
   }
}
