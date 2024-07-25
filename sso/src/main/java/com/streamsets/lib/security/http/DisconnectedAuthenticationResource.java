package com.streamsets.lib.security.http;

import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.Consumes;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.Status;

@Path("/v1/authentication")
public class DisconnectedAuthenticationResource {
   private final AuthenticationResourceHandler handler;
   private final DisconnectedSSOService ssoService;

   @Inject
   public DisconnectedAuthenticationResource(AuthenticationResourceHandler handler, DisconnectedSSOService ssoService) {
      this.handler = handler;
      this.ssoService = ssoService;
   }

   @Path("/login")
   @POST
   @Consumes({"application/json"})
   @Produces({"application/json"})
   public Response login(@Context HttpServletRequest httpRequest, LoginJson login) {
      return this.ssoService.isEnabled() ? this.handler.login(httpRequest, login) : Response.status(Status.SERVICE_UNAVAILABLE).build();
   }
}
