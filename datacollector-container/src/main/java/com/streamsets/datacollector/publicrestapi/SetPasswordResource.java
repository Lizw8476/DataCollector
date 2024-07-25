package com.streamsets.datacollector.publicrestapi;

import com.google.common.base.Preconditions;
import com.streamsets.datacollector.publicrestapi.usermgnt.RSetPassword;
import com.streamsets.datacollector.restapi.rbean.rest.OkRestResponse;
import com.streamsets.datacollector.restapi.rbean.rest.RestRequest;
import com.streamsets.datacollector.restapi.rbean.rest.RestResource;
import com.streamsets.datacollector.security.usermgnt.UsersManager;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import java.io.IOException;
import javax.annotation.security.PermitAll;
import javax.annotation.security.RolesAllowed;
import javax.inject.Inject;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;

@Path("/v1/usermanagement/users")
@RolesAllowed({"admin"})
@Produces({"application/json"})
@Api("usermanagement")
public class SetPasswordResource extends RestResource {
   private final UsersManager usersManager;

   @Inject
   public SetPasswordResource(UsersManager usersManager) {
      this.usersManager = usersManager;
   }

   @Path("/setPassword")
   @PermitAll
   @POST
   @ApiOperation("Set Password for User")
   public OkRestResponse setPassword(RestRequest request) throws IOException {
      Preconditions.checkArgument(request != null, "Missing payload");
      RSetPassword setPassword = (RSetPassword)request.getData();
      Preconditions.checkArgument(setPassword != null, "Missing setPassword");
      this.usersManager.setPasswordFromReset((String)setPassword.getId().getValue(), (String)setPassword.getResetToken().getValue(), (String)setPassword.getPassword().getValue());
      return (OkRestResponse)(new OkRestResponse()).setHttpStatusCode(204);
   }
}
