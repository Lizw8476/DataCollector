package com.streamsets.datacollector.restapi;

import javax.annotation.security.PermitAll;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;

@Path("/ping")
@PermitAll
public class RestAPI {
   @GET
   @Produces({"text/plain"})
   public String ping() {
      return "pong" + System.lineSeparator();
   }
}
