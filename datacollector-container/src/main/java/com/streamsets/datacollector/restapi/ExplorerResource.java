package com.streamsets.datacollector.restapi;

import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.execution.AclManager;
import com.streamsets.datacollector.execution.Manager;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.main.UserGroupManager;
import com.streamsets.datacollector.restapi.bean.UserJson;
import com.streamsets.datacollector.runner.explorer.Explorer;
import com.streamsets.datacollector.runner.explorer.Loader;
import com.streamsets.datacollector.runner.explorer.SearchRequestImpl;
import com.streamsets.datacollector.runner.explorer.Searcher;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.store.AclStoreTask;
import com.streamsets.datacollector.store.PipelineInfo;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.lib.security.http.SSOPrincipal;
import com.streamsets.systemexplorer.api.ExplorerSearcher;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.Authorization;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import javax.annotation.security.DenyAll;
import javax.annotation.security.PermitAll;
import javax.annotation.security.RolesAllowed;
import javax.inject.Inject;
import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.DefaultValue;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriInfo;
import javax.ws.rs.core.Response.Status;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Path("/v1")
@Api("explorer")
@DenyAll
@RequiresCredentialsDeployed
public class ExplorerResource {
   private static final Logger LOG = LoggerFactory.getLogger(ExplorerResource.class);
   private final Manager manager;
   private final PipelineStoreTask store;
   private final Configuration configuration;
   private final String user;
   private final StageLibraryTask stageLibraryTask;
   private final RuntimeInfo runtimeInfo;
   private final UserJson currentUser;

   @Inject
   public ExplorerResource(Manager manager, Configuration configuration, Principal principal, PipelineStoreTask store, AclStoreTask aclStore, RuntimeInfo runtimeInfo, UserGroupManager userGroupManager, StageLibraryTask stageLibraryTask) {
      this.configuration = configuration;
      this.user = principal.getName();
      this.store = store;
      this.stageLibraryTask = stageLibraryTask;
      PipelineBeanCreator.prepareForConnections(configuration, runtimeInfo);
      if (runtimeInfo.isDPMEnabled()) {
         this.currentUser = new UserJson((SSOPrincipal)principal);
      } else {
         this.currentUser = userGroupManager.getUser(principal);
      }

      if (runtimeInfo.isAclEnabled()) {
         this.manager = new AclManager(manager, aclStore, this.currentUser);
      } else {
         this.manager = manager;
      }

      this.runtimeInfo = runtimeInfo;
   }

   @Path("/pipeline/{pipelineId}/explorer-load/{stageId}")
   @POST
   @ApiOperation(
      value = "Loads explorer data",
      response = LoadResponseJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   //@RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin", "manager", "datacollector:manager", "dpm-system"})
   @PermitAll
   public Response startLoad(@PathParam("pipelineId") String pipelineId, @QueryParam("rev") String rev, @PathParam("stageId") String stageId, @QueryParam("reload") @DefaultValue("false") boolean reload, @QueryParam("timeout") @DefaultValue("60000") long timeout) throws PipelineException {
      PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
      RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
      Loader.Response response = this.manager.getExplorer(this.user, pipelineId, rev, stageId).load(reload, timeout);
      return Response.ok().type("application/json").entity(new LoadResponseJson(response)).build();
   }

   @Path("/pipeline/{pipelineId}/explorer-load/{stageId}")
   @GET
   @ApiOperation(
      value = "Returns explorer data load state",
      response = LoadResponseJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   //@RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin", "manager", "datacollector:manager", "dpm-system"})
   @PermitAll
   public Response getLoadState(@PathParam("pipelineId") String pipelineId, @QueryParam("rev") String rev, @PathParam("stageId") String stageId) throws PipelineException {
      PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
      RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
      Loader.Response response = this.manager.getExplorer(this.user, pipelineId, rev, stageId).getLoad();
      return Response.ok().type("application/json").entity(new LoadResponseJson(response)).build();
   }

   @Path("/pipeline/{pipelineId}/explorer-load/{stageId}")
   @DELETE
   @ApiOperation(
      value = "Cancels explorer data load",
      response = LoadResponseJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   //@RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin", "manager", "datacollector:manager", "dpm-system"})
   @PermitAll
   public Response cancelLoad(@PathParam("pipelineId") String pipelineId, @QueryParam("rev") String rev, @PathParam("stageId") String stageId) throws PipelineException {
      PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
      RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
      Loader.Response response = this.manager.getExplorer(this.user, pipelineId, rev, stageId).cancelLoad();
      return Response.ok().type("application/json").entity(new LoadResponseJson(response)).build();
   }

   @Path("/pipeline/{pipelineId}/explorer/{stageId}")
   @POST
   @ApiOperation(
      value = "Explorer search for pipeline stage",
      response = ExplorerSearchJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @Consumes({"application/json"})
   //@RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin", "manager", "datacollector:manager", "dpm-system"})
   @PermitAll
   public Response startSearch(@PathParam("pipelineId") String pipelineId, @QueryParam("rev") String rev, @PathParam("stageId") String stageId, @QueryParam("timeout") @DefaultValue("60000") long timeout, @QueryParam("element") @DefaultValue("") String element, @QueryParam("search") @DefaultValue("") String search, @QueryParam("extraDepth") @DefaultValue("0") int extraDepth, @QueryParam("upTruncate") @DefaultValue("false") boolean upTruncate, @QueryParam("offset") @DefaultValue("0") int offset, @QueryParam("len") @DefaultValue("100") int len, @Context UriInfo uriInfo) throws PipelineException {
      PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
      RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
      Explorer explorer = this.manager.getExplorer(this.user, pipelineId, rev, stageId);
      Map fixedElements = (Map)uriInfo.getQueryParameters().entrySet().stream().filter((e) -> {
         return ((String)e.getKey()).startsWith("fixed.") && ((String)e.getKey()).length() > "fixed.".length();
      }).collect(Collectors.toMap((e) -> {
         return ((String)e.getKey()).substring("fixed.".length());
      }, (e) -> {
         return (String)((List)e.getValue()).get(0);
      }));
      ExplorerSearcher.SearchRequest searchRequest = (new SearchRequestImpl(element)).setFixedSchemaElements(fixedElements).setSearch(search).setUpTruncate(upTruncate).setExtraDepth(extraDepth).setOffset(offset).setLen(len);
      Searcher.Response explorerSearch = explorer.search(searchRequest, timeout);
      return Response.ok().type("application/json").entity(new ExplorerSearchJson(explorerSearch)).build();
   }

   @Path("/pipeline/{pipelineId}/explorer/{stageId}/{searchId}")
   @GET
   @ApiOperation(
      value = "Return Explorer search status/data by explorer ID",
      response = ExplorerSearchJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   //@RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin", "manager", "datacollector:manager", "dpm-system"})
   @PermitAll
   public Response getSearch(@PathParam("pipelineId") String pipelineId, @PathParam("stageId") String stageId, @PathParam("searchId") String searchId) throws PipelineException {
      Explorer explorer = this.manager.getExplorer(searchId);
      if (explorer == null) {
         return Response.status(Status.NOT_FOUND).entity("Cannot find explorer with id " + searchId).build();
      } else {
         Searcher.Response explorerSearch = explorer.getSearch(searchId);
         return Response.ok().type("application/json").entity(new ExplorerSearchJson(explorerSearch)).build();
      }
   }

   @Path("/pipeline/{pipelineId}/explorer/{stageId}/{searchId}")
   @DELETE
   @ApiOperation(
      value = "Cancel Explorer search by explorer ID",
      response = ExplorerSearchJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   //@RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin", "manager", "datacollector:manager", "dpm-system"})
   @PermitAll
   public Response stopExplorer(@PathParam("pipelineId") String pipelineId, @PathParam("stageId") String stageId, @PathParam("searchId") String searchId) throws PipelineException {
      Explorer explorer = this.manager.getExplorer(searchId);
      if (explorer == null) {
         return Response.status(Status.NOT_FOUND).entity("Cannot find explorer for searchId " + searchId).build();
      } else {
         Searcher.Response explorerSearch = explorer.cancelSearch(searchId);
         return Response.ok().type("application/json").entity(new ExplorerSearchJson(explorerSearch)).build();
      }
   }
}
