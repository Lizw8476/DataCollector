package com.streamsets.datacollector.restapi;

import com.google.common.base.Preconditions;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.publicrestapi.usermgnt.RSetPassword;
import com.streamsets.datacollector.restapi.rbean.lang.RString;
import com.streamsets.datacollector.restapi.rbean.rest.OkPaginationRestResponse;
import com.streamsets.datacollector.restapi.rbean.rest.OkRestResponse;
import com.streamsets.datacollector.restapi.rbean.rest.PaginationInfo;
import com.streamsets.datacollector.restapi.rbean.rest.RestRequest;
import com.streamsets.datacollector.restapi.rbean.rest.RestResource;
import com.streamsets.datacollector.restapi.rbean.usermgnt.RChangePassword;
import com.streamsets.datacollector.restapi.rbean.usermgnt.RResetPasswordLink;
import com.streamsets.datacollector.restapi.rbean.usermgnt.RUser;
import com.streamsets.datacollector.security.usermgnt.User;
import com.streamsets.datacollector.security.usermgnt.UsersManager;
import com.streamsets.datacollector.util.AuthzRole;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.Authorization;
import java.io.IOException;
import java.security.Principal;
import java.util.Base64;
import java.util.List;
import java.util.stream.Collectors;
import javax.annotation.security.PermitAll;
import javax.annotation.security.RolesAllowed;
import javax.inject.Inject;
import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Context;
import org.jetbrains.annotations.NotNull;

@Path("/v1/usermanagement/users")
@RolesAllowed({"admin"})
@Produces({"application/json"})
@Api("usermanagement")
public class UserManagementResource extends RestResource {
   private final Principal principal;
   private final UsersManager usersManager;

   @Inject
   public UserManagementResource(UsersManager usersManager, Principal principal) {
      this.principal = principal;
      this.usersManager = usersManager;
   }

   private RUser getUser(RestRequest request) {
      Preconditions.checkArgument(request != null, "Missing payload");
      RUser user = (RUser)request.getData();
      Preconditions.checkArgument(user != null, "Missing user");
      Preconditions.checkArgument(user.getId() != null, "Missing user name");
      Preconditions.checkArgument(user.getRoles() != null, "Missing user roles");
      return user;
   }

   @NotNull RResetPasswordLink createResetPasswordLink(@PathParam("id") String id, boolean hasEmail, String resetToken) throws IOException {
      RSetPassword setPassword = new RSetPassword();
      setPassword.getId().setValue("");
      setPassword.getResetToken().setValue(resetToken);
      setPassword.getPassword().setValue("");
      RestRequest request = new RestRequest();
      request.setData(setPassword);
      String requestJson = ObjectMapperFactory.getOneLine().writeValueAsString(request);
      String requestJsonB64 = Base64.getUrlEncoder().encodeToString(requestJson.getBytes());
      String link = "http://localhost:18630/resetPassword?token=" + requestJsonB64;
      boolean smtpServerConfigured = false;
      RResetPasswordLink resetLink = new RResetPasswordLink();
      if (hasEmail && smtpServerConfigured) {
         User user = this.usersManager.get(id);
         if (user != null) {
            String email = null;
            if (email != null) {
               resetLink.getSentByEmail().setValue(true);
            }
         }
      } else {
         resetLink.getLink().setValue(link);
         resetLink.getSentByEmail().setValue(false);
      }

      return resetLink;
   }

   @POST
   @Consumes({"application/json"})
   @ApiOperation(
      value = "Creates User",
      authorizations = {@Authorization("basic")}
   )
   public OkRestResponse create(RestRequest request) throws IOException {
      RUser user = this.getUser(request);
      String resetToken = this.usersManager.create((String)user.getId().getValue(), (String)user.getEmail().getValue(), (List)user.getGroups().stream().map((g) -> {
         return (String)g.getValue();
      }).collect(Collectors.toList()), (List)user.getRoles().stream().map((r) -> {
         return (String)r.getValue();
      }).collect(Collectors.toList()));
      Preconditions.checkNotNull(resetToken, "User already exists");
      RResetPasswordLink resetLink = this.createResetPasswordLink((String)user.getId().getValue(), !((String)user.getEmail().getValue()).isEmpty(), resetToken);
      return (OkRestResponse)((OkRestResponse)(new OkRestResponse()).setHttpStatusCode(201)).setData(resetLink);
   }

   @Path("/{id}")
   @POST
   @Consumes({"application/json"})
   @ApiOperation(
      value = "Update User",
      authorizations = {@Authorization("basic")}
   )
   public OkRestResponse update(@PathParam("id") String id, RestRequest request) throws IOException {
      RUser user = this.getUser(request);
      Preconditions.checkArgument(id.equals(user.getId().getValue()), "Payload user ID does not match ID in URL");
      List groups = (List)user.getGroups().stream().map((r) -> {
         return (String)r.getValue();
      }).collect(Collectors.toList());
      List roles = (List)user.getRoles().stream().map((r) -> {
         return (String)r.getValue();
      }).collect(Collectors.toList());
      this.usersManager.update((String)user.getId().getValue(), (String)user.getEmail().getValue(), groups, roles);
      return (OkRestResponse)((OkRestResponse)(new OkRestResponse()).setHttpStatusCode(200)).setData(user);
   }

   @Path("/{id}")
   @DELETE
   @ApiOperation(
      value = "Delete User",
      authorizations = {@Authorization("basic")}
   )
   public OkRestResponse delete(@PathParam("id") String id) throws IOException {
      this.usersManager.delete(id);
      return (OkRestResponse)(new OkRestResponse()).setHttpStatusCode(200);
   }

   private boolean isValidRole(String role) {
      String[] var2 = AuthzRole.ALL_ROLES;
      int var3 = var2.length;

      for(int var4 = 0; var4 < var3; ++var4) {
         String r = var2[var4];
         if (r.equals(role)) {
            return true;
         }
      }

      return false;
   }

   @GET
   @ApiOperation(
      value = "List Users",
      authorizations = {@Authorization("basic")}
   )
   public OkPaginationRestResponse list(@Context PaginationInfo paginationInfo) throws IOException {
      paginationInfo = paginationInfo != null ? paginationInfo : new PaginationInfo();
      List users = (List)this.usersManager.listUsers().stream().map((u) -> {
         RUser user = new RUser();
         user.getId().setValue(u.getUser());
         user.getEmail().setValue(u.getEmail());
         List rGroups = u.getGroups().stream().map((r) -> {
            return new RString(r);
         }).collect(Collectors.toList());
         user.setGroups(rGroups);
         List<RString> rRoles = u.getRoles().stream().filter((r) -> {
            return this.isValidRole(r);
         }).map((r) -> {
            return new RString(r);
         }).collect(Collectors.toList());
         user.setRoles(rRoles);
         return user;
      }).collect(Collectors.toList());
      return (OkPaginationRestResponse)((OkPaginationRestResponse)(new OkPaginationRestResponse(paginationInfo)).setHttpStatusCode(200)).setData(users);
   }

   @Path("/{id}/changePassword")
   @PermitAll
   @POST
   @ApiOperation(
      value = "Change Password for User",
      authorizations = {@Authorization("basic")}
   )
   public OkRestResponse changePassword(@PathParam("id") String id, RestRequest request) throws IOException {
      Preconditions.checkArgument(request != null, "Missing payload");
      RChangePassword changePassword = (RChangePassword)request.getData();
      Preconditions.checkArgument(changePassword != null, "Missing changePassword");
      Preconditions.checkArgument(this.principal.getName().equals(changePassword.getId().getValue()), "Payload user ID does not match current user ID");
      Preconditions.checkArgument(this.principal.getName().equals(id), "User ID in URL does not match current user ID");
      this.usersManager.changePassword((String)changePassword.getId().getValue(), (String)changePassword.getOldPassword().getValue(), (String)changePassword.getNewPassword().getValue());
      return (OkRestResponse)(new OkRestResponse()).setHttpStatusCode(204);
   }

   @Path("/{id}/resetPassword")
   @POST
   @ApiOperation(
      value = "Reset Password for User",
      authorizations = {@Authorization("basic")}
   )
   public OkRestResponse resetPassword(@PathParam("id") String id) throws IOException {
      User user = this.usersManager.get(id);
      Preconditions.checkNotNull(user, "user not found");
      String resetToken = this.usersManager.resetPassword(id);
      RResetPasswordLink resetLink = this.createResetPasswordLink(id, !user.getEmail().isEmpty(), resetToken);
      return (OkRestResponse)((OkRestResponse)(new OkRestResponse()).setHttpStatusCode(200)).setData(resetLink);
   }
}
