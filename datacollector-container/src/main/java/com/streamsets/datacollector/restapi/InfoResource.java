package com.streamsets.datacollector.restapi;

import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.main.UserGroupManager;
import com.streamsets.datacollector.restapi.bean.UserJson;
import com.streamsets.datacollector.usagestats.StatsCollector;
import com.streamsets.datacollector.util.PipelineException;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.Authorization;
import java.io.IOException;
import java.security.Principal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.security.DenyAll;
import javax.annotation.security.PermitAll;
import javax.annotation.security.RolesAllowed;
import javax.inject.Inject;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.SecurityContext;
import javax.ws.rs.core.Response.Status;

@Path("/v1/system")
@Api("system")
@DenyAll
@RequiresCredentialsDeployed
public class InfoResource {
   private final BuildInfo buildInfo;
   private final RuntimeInfo runtimeInfo;
   private final StatsCollector statsCollector;
   private final UserGroupManager userGroupManager;

   @Inject
   public InfoResource(BuildInfo buildInfo, RuntimeInfo runtimeInfo, StatsCollector statsCollector, UserGroupManager userGroupManager) {
      this.buildInfo = buildInfo;
      this.runtimeInfo = runtimeInfo;
      this.statsCollector = statsCollector;
      this.userGroupManager = userGroupManager;
   }

   @GET
   @Path("/info")
   @ApiOperation(
      value = "Returns SDC Info",
      response = Map.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   public Response getBuildInfo() throws PipelineException, IOException {
      return Response.status(Status.OK).entity(this.buildInfo).build();
   }

   @GET
   @Path("/info/currentUser")
   @ApiOperation(
      value = "Returns User Info",
      response = Map.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   public Response getUserInfo(@Context SecurityContext context) throws PipelineException, IOException {
      Map map = new HashMap();
      List roles = new ArrayList();
      new ArrayList();
      Principal principal = context.getUserPrincipal();
      String user;
      if (principal != null) {
         user = principal.getName();
         if (context.isUserInRole("guest") || context.isUserInRole("datacollector:guest")) {
            roles.add("guest");
         }

         if (context.isUserInRole("manager") || context.isUserInRole("datacollector:manager")) {
            roles.add("manager");
         }

         if (context.isUserInRole("creator") || context.isUserInRole("datacollector:creator")) {
            roles.add("creator");
         }

         if (!context.isUserInRole("admin") && !context.isUserInRole("datacollector:admin")) {
            if (context.isUserInRole("admin-activation")) {
               roles.add("admin-activation");
            }
         } else {
            roles.add("admin");
         }

         if (context.isUserInRole("disconnected-sso")) {
            roles.add("disconnected-sso");
         }
      } else {
         user = "admin";
         roles.add("admin");
      }

      UserJson userJson = this.userGroupManager.getUser(principal);
      map.put("user", user);
      map.put("roles", roles);
      map.put("groups", userJson != null ? userJson.getGroups() : null);
      return Response.status(Status.OK).entity(map).build();
   }

   @GET
   @Path("/info/serverTime")
   @ApiOperation(
      value = "Returns Server Time",
      response = Map.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   public Response getServerTime(@Context SecurityContext context) throws PipelineException, IOException {
      Map map = new HashMap();
      map.put("serverTime", System.currentTimeMillis());
      return Response.status(Status.OK).entity(map).build();
   }

   @GET
   @Path("/info/remote")
   @ApiOperation(
      value = "Returns Remote Server Info",
      response = Map.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   public Response getRemoteInfo(@Context SecurityContext context) throws PipelineException, IOException {
      Map map = new HashMap();
      map.put("registrationStatus", this.runtimeInfo.isRemoteRegistrationSuccessful());
      return Response.status(Status.OK).entity(map).build();
   }

   @GET
   @Path("/info/id")
   @ApiOperation(
      value = "SDC id",
      response = Map.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   public Response getSdcId(@Context SecurityContext context) throws PipelineException, IOException {
      Map map = new HashMap();
      map.put("id", this.runtimeInfo.getId());
      return Response.status(Status.OK).entity(map).build();
   }

   @GET
   @Path("/stats")
   @ApiOperation(
      value = "Stats status",
      response = Map.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   public Response getStatus() throws PipelineException, IOException {
      Map map = new HashMap();
      map.put("opted", this.statsCollector.isOpted());
      map.put("active", this.statsCollector.isTelemetryActive());
      if (this.statsCollector.isTelemetryActive()) {
         map.put("stats", this.statsCollector.getTelemetryStatsInfo().snapshot());
      }

      return Response.status(Status.OK).entity(map).build();
   }

   @POST
   @Path("/stats")
   @ApiOperation(
      value = "Stats status change",
      response = Map.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   @RolesAllowed({"admin", "datacollector:admin"})
   public Response setStatus(@QueryParam("active") boolean active) throws PipelineException, IOException {
      this.statsCollector.setTelemetryActive(active);
      Map map = new HashMap();
      map.put("opted", this.statsCollector.isOpted());
      map.put("active", this.statsCollector.isTelemetryActive());
      if (this.statsCollector.isTelemetryActive()) {
         map.put("stats", this.statsCollector.getTelemetryStatsInfo().snapshot());
      }

      return Response.status(Status.OK).entity(map).build();
   }
}
