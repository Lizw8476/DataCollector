package com.streamsets.datacollector.restapi;

import com.streamsets.datacollector.restapi.rbean.lang.RString;
import com.streamsets.datacollector.restapi.rbean.rest.OkPaginationRestResponse;
import com.streamsets.datacollector.restapi.rbean.rest.PaginationInfo;
import com.streamsets.datacollector.security.usermgnt.UsersManager;
import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;
import javax.annotation.security.RolesAllowed;
import javax.inject.Inject;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Context;

@Path("/v1/usermanagement/groups")
@RolesAllowed({"admin"})
@Produces({"application/json"})
public class GroupManagementResource {
   private final UsersManager usersManager;

   @Inject
   public GroupManagementResource(UsersManager usersManager) {
      this.usersManager = usersManager;
   }

   @GET
   public OkPaginationRestResponse list(@Context PaginationInfo paginationInfo) throws IOException {
      paginationInfo = paginationInfo != null ? paginationInfo : new PaginationInfo();
      List groups = (List)this.usersManager.listGroups().stream().map(RString::new).collect(Collectors.toList());
      return (OkPaginationRestResponse)((OkPaginationRestResponse)(new OkPaginationRestResponse(paginationInfo)).setHttpStatusCode(200)).setData(groups);
   }
}
