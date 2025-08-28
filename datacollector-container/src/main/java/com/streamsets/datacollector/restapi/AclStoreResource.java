package com.streamsets.datacollector.restapi;

import com.google.common.base.Predicate;
import com.google.common.collect.Collections2;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.main.UserGroupManager;
import com.streamsets.datacollector.restapi.bean.UserJson;
import com.streamsets.datacollector.store.AclStoreTask;
import com.streamsets.datacollector.store.PipelineInfo;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.store.impl.AclPipelineStoreTask;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.lib.security.acl.AclDtoJsonMapper;
import com.streamsets.lib.security.acl.dto.Acl;
import com.streamsets.lib.security.acl.dto.Permission;
import com.streamsets.lib.security.acl.dto.ResourceType;
import com.streamsets.lib.security.acl.dto.SubjectType;
import com.streamsets.lib.security.acl.json.AclJson;
import com.streamsets.lib.security.acl.json.PermissionJson;
import com.streamsets.lib.security.http.SSOPrincipal;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.Authorization;
import java.net.URISyntaxException;
import java.security.Principal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import javax.annotation.security.DenyAll;
import javax.annotation.security.PermitAll;
import javax.annotation.security.RolesAllowed;
import javax.inject.Inject;
import javax.ws.rs.Consumes;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.SecurityContext;

@Path("/v1/acl")
@Api("acl")
@DenyAll
@RequiresCredentialsDeployed
public class AclStoreResource {
   private final PipelineStoreTask store;
   private final AclStoreTask aclStore;
   private final UserJson currentUser;

   @Inject
   public AclStoreResource(Principal principal, PipelineStoreTask store, AclStoreTask aclStore, RuntimeInfo runtimeInfo, UserGroupManager userGroupManager) {
      if (runtimeInfo.isDPMEnabled()) {
         this.currentUser = new UserJson((SSOPrincipal)principal);
      } else {
         this.currentUser = userGroupManager.getUser(principal);
      }

      if (runtimeInfo.isAclEnabled()) {
         this.store = new AclPipelineStoreTask(store, aclStore, this.currentUser);
      } else {
         this.store = store;
      }

      this.aclStore = aclStore;
   }

   @Path("/{pipelineId}")
   @GET
   @ApiOperation(
      value = "Get Pipeline ACL",
      authorizations = {@Authorization("basic")}
   )
   @Consumes({"application/json"})
   @Produces({"application/json"})
   @PermitAll
   public Response getAcl(@PathParam("pipelineId") String name, @Context SecurityContext context) throws PipelineException, URISyntaxException {
      PipelineInfo pipelineInfo = this.store.getInfo(name);
      RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
      Acl acl = this.aclStore.getAcl(name);
      if (acl == null && this.currentUser != null && (pipelineInfo.getCreator().equals(this.currentUser.getName()) || context.isUserInRole("admin") || context.isUserInRole("datacollector:admin"))) {
         acl = new Acl();
         acl.setResourceId(name);
         acl.setResourceOwner(pipelineInfo.getCreator());
         acl.setResourceType(ResourceType.PIPELINE);
         acl.setResourceCreatedTime(pipelineInfo.getCreated().getTime());
         acl.setLastModifiedBy(pipelineInfo.getCreator());
         acl.setLastModifiedOn(System.currentTimeMillis());
         Permission ownerPermission = new Permission();
         ownerPermission.setSubjectId(pipelineInfo.getCreator());
         ownerPermission.setSubjectType(SubjectType.USER);
         ownerPermission.setLastModifiedOn(pipelineInfo.getCreated().getTime());
         ownerPermission.setLastModifiedBy(pipelineInfo.getCreator());
         ownerPermission.getActions().addAll(ResourceType.PIPELINE.getActions());
         acl.getPermissions().add(ownerPermission);
      }

      return Response.ok(AclDtoJsonMapper.INSTANCE.toAclJson(acl)).build();
   }

   @Path("/{pipelineId}")
   @POST
   @ApiOperation(
      value = "Update Pipeline ACL",
      authorizations = {@Authorization("basic")}
   )
   @Consumes({"application/json"})
   @Produces({"application/json"})
   @PermitAll
   public Response saveAcl(@PathParam("pipelineId") String name, @Context SecurityContext context, AclJson aclJson) throws PipelineException, URISyntaxException {
      PipelineInfo pipelineInfo = this.store.getInfo(name);
      RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
      Acl existingAcl = this.aclStore.getAcl(name);
      if (existingAcl != null) {
         if (!existingAcl.getResourceOwner().equals(this.currentUser.getName()) && !context.isUserInRole("admin") && !context.isUserInRole("datacollector:admin")) {
            throw new PipelineException(ContainerError.CONTAINER_01201, new Object[]{name});
         }
      } else if (!pipelineInfo.getCreator().equals(this.currentUser.getName()) && !context.isUserInRole("admin") && !context.isUserInRole("datacollector:admin")) {
         throw new PipelineException(ContainerError.CONTAINER_01201, new Object[]{name});
      }

      this.aclStore.saveAcl(name, AclDtoJsonMapper.INSTANCE.asAclDto(aclJson));
      return Response.ok().build();
   }

   @Path("/{pipelineId}/permissions")
   @GET
   @ApiOperation(
      value = "Return pipeline permissions for given pipeline ID",
      response = PermissionJson.class,
      responseContainer = "List",
      authorizations = {@Authorization("basic")}
   )
   @Consumes({"application/json"})
   @Produces({"application/json"})
   @PermitAll
   public Response getPermissions(@PathParam("pipelineId") String name) throws PipelineException {
      PipelineInfo pipelineInfo = this.store.getInfo(name);
      RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
      List permissionList = new ArrayList();
      Acl acl = this.aclStore.getAcl(name);
      if (acl != null && this.currentUser != null) {
         final List subjectIds = new ArrayList();
         subjectIds.add(this.currentUser.getName());
         if (this.currentUser.getGroups() != null) {
            subjectIds.addAll(this.currentUser.getGroups());
         }

         Collection permissions = Collections2.filter(acl.getPermissions(), new Predicate<Permission>() {
            public boolean apply(Permission permission) {
               return subjectIds.contains(permission.getSubjectId());
            }
         });
         permissionList = new ArrayList(permissions);
      } else if (this.currentUser != null && pipelineInfo.getCreator().equals(this.currentUser.getName())) {
         Permission ownerPermission = new Permission();
         ownerPermission.setSubjectId(pipelineInfo.getCreator());
         ownerPermission.setSubjectType(SubjectType.USER);
         ownerPermission.getActions().addAll(ResourceType.PIPELINE.getActions());
         permissionList.add(ownerPermission);
      }

      return Response.ok(AclDtoJsonMapper.INSTANCE.toPermissionsJson(permissionList)).build();
   }

   @Path("/pipelines/subjects")
   @GET
   @ApiOperation(
      value = "Get all Subjects in Pipeline ACL",
      response = Map.class,
      authorizations = {@Authorization("basic")}
   )
   @Consumes({"application/json"})
   @Produces({"application/json"})
   //@RolesAllowed({"admin", "datacollector:admin"})
   @PermitAll
   public Response getSubjectsInAcls() throws PipelineException {
      RestAPIUtils.injectPipelineInMDC("*");
      return Response.ok(this.aclStore.getSubjectsInAcls()).build();
   }

   @Path("/pipelines/subjects")
   @POST
   @ApiOperation(
      value = "Update Subjects in Pipeline ACL",
      authorizations = {@Authorization("basic")}
   )
   @Consumes({"application/json"})
   @Produces({"application/json"})
   //@RolesAllowed({"admin", "datacollector:admin"})
   @PermitAll
   public Response updateSubjectsInAcls(Map subjectMapping) throws PipelineException {
      RestAPIUtils.injectPipelineInMDC("*");
      this.aclStore.updateSubjectsInAcls(subjectMapping);
      return Response.ok().build();
   }
}
