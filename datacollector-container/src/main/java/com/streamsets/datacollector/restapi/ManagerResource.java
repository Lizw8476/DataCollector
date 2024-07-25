package com.streamsets.datacollector.restapi;

import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.event.json.MetricRegistryJson;
import com.streamsets.datacollector.execution.AclManager;
import com.streamsets.datacollector.execution.Manager;
import com.streamsets.datacollector.execution.PipelineState;
import com.streamsets.datacollector.execution.PipelineStatus;
import com.streamsets.datacollector.execution.Runner;
import com.streamsets.datacollector.execution.SnapshotStore;
import com.streamsets.datacollector.execution.StartPipelineContextBuilder;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.main.UserGroupManager;
import com.streamsets.datacollector.restapi.bean.AlertInfoJson;
import com.streamsets.datacollector.restapi.bean.BeanHelper;
import com.streamsets.datacollector.restapi.bean.ErrorMessageJson;
import com.streamsets.datacollector.restapi.bean.MultiStatusResponseJson;
import com.streamsets.datacollector.restapi.bean.PipelineStateJson;
import com.streamsets.datacollector.restapi.bean.RecordJson;
import com.streamsets.datacollector.restapi.bean.SampledRecordJson;
import com.streamsets.datacollector.restapi.bean.SnapshotDataJson;
import com.streamsets.datacollector.restapi.bean.SnapshotInfoJson;
import com.streamsets.datacollector.restapi.bean.SourceOffsetJson;
import com.streamsets.datacollector.restapi.bean.UserJson;
import com.streamsets.datacollector.runner.PipelineRuntimeException;
import com.streamsets.datacollector.store.AclStoreTask;
import com.streamsets.datacollector.store.PipelineInfo;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.store.impl.AclPipelineStoreTask;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.util.ControlHubUtil;
import com.streamsets.datacollector.util.EdgeUtil;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.lib.security.http.SSOPrincipal;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import io.swagger.annotations.Authorization;
import java.security.Principal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import javax.annotation.security.DenyAll;
import javax.annotation.security.PermitAll;
import javax.annotation.security.RolesAllowed;
import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.DELETE;
import javax.ws.rs.DefaultValue;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.PUT;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.SecurityContext;
import javax.ws.rs.core.Response.Status;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Path("/v1")
@Api("manager")
@DenyAll
@RequiresCredentialsDeployed
public class ManagerResource {
   private final String user;
   private final List groups;
   private final String email;
   private final Manager manager;
   private final PipelineStoreTask store;
   private final RuntimeInfo runtimeInfo;
   private final SnapshotStore snapshotStore;
   private static final Logger LOG = LoggerFactory.getLogger(ManagerResource.class);

   @Inject
   public ManagerResource(Manager manager, Principal principal, PipelineStoreTask store, AclStoreTask aclStore, RuntimeInfo runtimeInfo, UserGroupManager userGroupManager, SnapshotStore snapshotStore) {
      this.user = principal.getName();
      this.runtimeInfo = runtimeInfo;
      this.snapshotStore = snapshotStore;
      UserJson currentUser;
      if (runtimeInfo.isDPMEnabled() && !runtimeInfo.isRemoteSsoDisabled()) {
         currentUser = new UserJson((SSOPrincipal)principal);
      } else {
         currentUser = userGroupManager.getUser(principal);
      }

      this.email = currentUser == null ? null : currentUser.getEmail();
      this.groups = currentUser == null ? Collections.emptyList() : currentUser.getGroups();
      if (runtimeInfo.isAclEnabled()) {
         this.manager = new AclManager(manager, aclStore, currentUser);
         this.store = new AclPipelineStoreTask(store, aclStore, currentUser);
      } else {
         this.manager = manager;
         this.store = store;
      }

   }

   @Path("/pipelines/status")
   @GET
   @ApiOperation(
      value = "Returns all Pipeline Status",
      response = PipelineStateJson.class,
      responseContainer = "Map",
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   public Response getAllPipelineStatus() throws PipelineException {
      RestAPIUtils.injectPipelineInMDC("*");
      List pipelineStateList = this.manager.getPipelines();
      Map pipelineStateMap = new HashMap();
      Iterator var3 = pipelineStateList.iterator();

      while(var3.hasNext()) {
         PipelineState pipelineState = (PipelineState)var3.next();
         pipelineStateMap.put(pipelineState.getPipelineId(), BeanHelper.wrapPipelineState(pipelineState, true));
      }

      return Response.ok().type("application/json").entity(pipelineStateMap).build();
   }

   @Path("/pipeline/{pipelineId}/status")
   @GET
   @ApiOperation(
      value = "Returns Pipeline Status for the given pipeline",
      response = PipelineStateJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   public Response getPipelineStatus(@PathParam("pipelineId") String pipelineId, @QueryParam("rev") @DefaultValue("0") String rev, @QueryParam("onlyIfExists") boolean onlyIfExists, @QueryParam("jobId") String jobId, @QueryParam("jobRunCount") String jobRunCount, @Context HttpServletRequest request) throws PipelineException {
      if (pipelineId != null && this.store.hasPipeline(pipelineId)) {
         PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
         RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
         return Response.ok().type("application/json").entity(BeanHelper.wrapPipelineState(this.manager.getPipelineState(pipelineId, rev))).build();
      } else {
         return pipelineId != null && jobId != null && jobRunCount != null && ControlHubUtil.canReadJob(this.runtimeInfo, request, jobId) ? Response.ok().type("application/json").entity(BeanHelper.wrapPipelineState(this.manager.getPipelineStateFromRunHistory(jobId, jobRunCount))).build() : Response.ok(null).build();
      }
   }

   @Path("/pipeline/{pipelineId}/start")
   @POST
   @ApiOperation(
      value = "Start Pipeline",
      response = PipelineStateJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"manager", "admin", "datacollector:manager", "datacollector:admin", "dpm-system"})
   public Response startPipeline(@PathParam("pipelineId") String pipelineId, @QueryParam("rev") @DefaultValue("0") String rev, @ApiParam(name = "runtimeParameters",value = "Runtime Parameters to override Pipeline Parameters value") Map<String, Object> runtimeParameters) throws StageException, PipelineException {
      if (pipelineId != null) {
         PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
         RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
         if (this.manager.isRemotePipeline(pipelineId, rev)) {
            throw new PipelineException(ContainerError.CONTAINER_01101, new Object[]{"START_PIPELINE", pipelineId});
         } else {
            PipelineState pipelineState = this.manager.getPipelineState(pipelineId, rev);
            if (pipelineState.getExecutionMode() == ExecutionMode.SLAVE) {
               throw new PipelineException(ContainerError.CONTAINER_01601, new Object[]{pipelineId, pipelineState.getExecutionMode()});
            } else {
               try {
                  Runner runner = this.manager.getRunner(pipelineId, rev);
                  runner.start((new StartPipelineContextBuilder(this.user)).withGroups(this.groups).withEmail(this.email).withRuntimeParameters(runtimeParameters).build());
                  return Response.ok().type("application/json").entity(BeanHelper.wrapPipelineState(runner.getState())).build();
               } catch (PipelineRuntimeException var7) {
                  if (var7.getErrorCode() == ContainerError.CONTAINER_0165) {
                     return Response.status(Status.BAD_REQUEST).type("application/json").entity(BeanHelper.wrapIssues(var7.getIssues())).build();
                  } else {
                     throw var7;
                  }
               }
            }
         }
      } else {
         return Response.noContent().build();
      }
   }

   @Path("/pipelines/start")
   @POST
   @ApiOperation(
      value = "Start multiple Pipelines",
      response = MultiStatusResponseJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"manager", "admin", "datacollector:manager", "datacollector:admin"})
   public Response startPipelines(List pipelineIds) throws StageException, PipelineException {
      List successEntities = new ArrayList();
      List errorMessages = new ArrayList();
      Iterator var4 = pipelineIds.iterator();

      while(var4.hasNext()) {
         String pipelineId = (String)var4.next();
         if (pipelineId != null) {
            PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
            RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
            if (this.manager.isRemotePipeline(pipelineId, "0")) {
               errorMessages.add("Cannot start a remote pipeline: " + pipelineId);
            } else {
               PipelineState pipelineState = this.manager.getPipelineState(pipelineId, "0");
               if (pipelineState.getExecutionMode() == ExecutionMode.SLAVE) {
                  errorMessages.add(Utils.format(ContainerError.CONTAINER_01601.getMessage(), new Object[]{pipelineId, pipelineState.getExecutionMode()}));
               } else {
                  Runner runner = this.manager.getRunner(pipelineId, "0");

                  try {
                     runner.start((new StartPipelineContextBuilder(this.user)).build());
                     successEntities.add(runner.getState());
                  } catch (Exception var10) {
                     errorMessages.add("Failed starting pipeline: " + pipelineId + ". Error: " + var10.getMessage());
                  }
               }
            }
         }
      }

      return Response.status(207).type("application/json").entity(new MultiStatusResponseJson(successEntities, errorMessages)).build();
   }

   @Path("/pipeline/{pipelineId}/stop")
   @POST
   @ApiOperation(
      value = "Stop Pipeline",
      response = PipelineStateJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"manager", "admin", "datacollector:manager", "datacollector:admin", "dpm-system"})
   public Response stopPipeline(@PathParam("pipelineId") String pipelineId, @QueryParam("rev") @DefaultValue("0") String rev, @Context SecurityContext context) throws PipelineException {
      PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
      RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
      if (this.manager.isRemotePipeline(pipelineId, rev) && !context.isUserInRole("admin") && !context.isUserInRole("datacollector:admin")) {
         throw new PipelineException(ContainerError.CONTAINER_01101, new Object[]{"STOP_PIPELINE", pipelineId});
      } else {
         Runner runner = this.manager.getRunner(pipelineId, rev);
         Utils.checkState(runner.getState().getExecutionMode() != ExecutionMode.SLAVE, "This operation is not supported in SLAVE mode");
         runner.stop(this.user);
         return Response.ok().type("application/json").entity(BeanHelper.wrapPipelineState(runner.getState())).build();
      }
   }

   @Path("/pipelines/stop")
   @POST
   @ApiOperation(
      value = "Stop multiple Pipelines",
      response = MultiStatusResponseJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"manager", "admin", "datacollector:manager", "datacollector:admin"})
   public Response stopPipelines(List pipelineIds, @Context SecurityContext context) throws StageException, PipelineException {
      List successEntities = new ArrayList();
      List errorMessages = new ArrayList();
      Iterator var5 = pipelineIds.iterator();

      while(true) {
         while(true) {
            String pipelineId;
            do {
               if (!var5.hasNext()) {
                  return Response.status(207).type("application/json").entity(new MultiStatusResponseJson(successEntities, errorMessages)).build();
               }

               pipelineId = (String)var5.next();
            } while(pipelineId == null);

            PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
            RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
            if (this.manager.isRemotePipeline(pipelineId, "0") && !context.isUserInRole("admin") && !context.isUserInRole("datacollector:admin")) {
               errorMessages.add("Cannot stop a remote pipeline: " + pipelineId);
            } else {
               Runner runner = this.manager.getRunner(pipelineId, "0");

               try {
                  Utils.checkState(runner.getState().getExecutionMode() != ExecutionMode.SLAVE, "This operation is not supported in SLAVE mode");
                  runner.stop(this.user);
                  successEntities.add(runner.getState());
               } catch (Exception var10) {
                  errorMessages.add("Failed stopping pipeline: " + pipelineId + ". Error: " + var10.getMessage());
               }
            }
         }
      }
   }

   @Path("/pipeline/{pipelineId}/forceStop")
   @POST
   @ApiOperation(
      value = "Force Stop Pipeline",
      response = PipelineStateJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"manager", "admin", "datacollector:manager", "datacollector:admin", "dpm-system"})
   public Response forceStopPipeline(@PathParam("pipelineId") String pipelineId, @QueryParam("rev") @DefaultValue("0") String rev, @Context SecurityContext context) throws PipelineException {
      PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
      RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
      if (this.manager.isRemotePipeline(pipelineId, rev) && !context.isUserInRole("admin") && !context.isUserInRole("datacollector:admin")) {
         throw new PipelineException(ContainerError.CONTAINER_01101, new Object[]{"FORCE_QUIT_PIPELINE", pipelineId});
      } else {
         Runner runner = this.manager.getRunner(pipelineId, rev);
         Utils.checkState(runner.getState().getExecutionMode() == ExecutionMode.STANDALONE || runner.getState().getExecutionMode() == ExecutionMode.STREAMING || runner.getState().getExecutionMode() == ExecutionMode.BATCH, Utils.format("This operation is not supported in {} mode", new Object[]{runner.getState().getExecutionMode()}));
         runner.forceQuit(this.user);
         return Response.ok().type("application/json").entity(BeanHelper.wrapPipelineState(runner.getState())).build();
      }
   }

   @Path("/pipelines/forceStop")
   @POST
   @ApiOperation(
      value = "Force Stop multiple Pipelines",
      response = MultiStatusResponseJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"manager", "admin", "datacollector:manager", "datacollector:admin"})
   public Response forceStopPipelines(List pipelineIds, @Context SecurityContext context) throws PipelineException {
      List successEntities = new ArrayList();
      List errorMessages = new ArrayList();
      Iterator var5 = pipelineIds.iterator();

      while(true) {
         while(true) {
            String pipelineId;
            do {
               if (!var5.hasNext()) {
                  return Response.status(207).type("application/json").entity(new MultiStatusResponseJson(successEntities, errorMessages)).build();
               }

               pipelineId = (String)var5.next();
            } while(pipelineId == null);

            PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
            RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
            if (this.manager.isRemotePipeline(pipelineId, "0") && !context.isUserInRole("admin") && !context.isUserInRole("datacollector:admin")) {
               errorMessages.add("Cannot force stop a remote pipeline: " + pipelineId);
            } else {
               Runner runner = this.manager.getRunner(pipelineId, "0");

               try {
                  Utils.checkState(runner.getState().getExecutionMode() == ExecutionMode.STANDALONE || runner.getState().getExecutionMode() == ExecutionMode.STREAMING || runner.getState().getExecutionMode() == ExecutionMode.BATCH, Utils.format("This operation is not supported in {} mode", new Object[]{runner.getState().getExecutionMode()}));
                  runner.forceQuit(this.user);
                  successEntities.add(runner.getState());
               } catch (Exception var10) {
                  errorMessages.add("Failed to force stop pipeline: " + pipelineId + ". Error: " + var10.getMessage());
               }
            }
         }
      }
   }

   @Path("/pipeline/{pipelineId}/committedOffsets")
   @GET
   @ApiOperation(
      value = "Return Committed Offsets. Note: Returned offset format will change between releases.",
      response = SourceOffsetJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"manager", "admin", "datacollector:manager", "datacollector:admin", "dpm-system"})
   public Response getCommittedOffsets(@PathParam("pipelineId") String pipelineId, @QueryParam("rev") @DefaultValue("0") String rev) throws PipelineException {
      PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
      RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
      Runner runner = this.manager.getRunner(pipelineId, rev);
      return Response.ok().type("application/json").entity(BeanHelper.wrapSourceOffset(runner.getCommittedOffsets())).build();
   }

   @Path("/pipeline/{pipelineId}/committedOffsets")
   @POST
   @ApiOperation(
      value = "Update Pipeline Committed Offsets.",
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"manager", "admin", "datacollector:manager", "datacollector:admin", "dpm-system"})
   public Response updateCommittedOffsets(@PathParam("pipelineId") String pipelineId, @QueryParam("rev") @DefaultValue("0") String rev, SourceOffsetJson sourceOffset) throws PipelineException {
      PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
      RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
      Runner runner = this.manager.getRunner(pipelineId, rev);
      runner.updateCommittedOffsets(BeanHelper.unwrapSourceOffset(sourceOffset));
      return Response.ok().build();
   }

   @Path("/pipeline/{pipelineId}/resetOffset")
   @POST
   @ApiOperation(
      value = "Reset Origin Offset",
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"manager", "admin", "datacollector:manager", "datacollector:admin", "dpm-system"})
   public Response resetOffset(@PathParam("pipelineId") String name, @QueryParam("rev") @DefaultValue("0") String rev) throws PipelineException {
      PipelineInfo pipelineInfo = this.store.getInfo(name);
      RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
      if (this.manager.isRemotePipeline(name, rev)) {
         throw new PipelineException(ContainerError.CONTAINER_01101, new Object[]{"RESET_OFFSET", name});
      } else {
         Runner runner = this.manager.getRunner(name, rev);
         runner.resetOffset("user");
         return Response.ok().build();
      }
   }

   @Path("/pipelines/resetOffsets")
   @POST
   @ApiOperation(
      value = "Reset Origin Offset for multiple pipelines",
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"manager", "admin", "datacollector:manager", "datacollector:admin"})
   public Response resetOffsets(List pipelineIds) throws PipelineException {
      Iterator var2 = pipelineIds.iterator();

      while(var2.hasNext()) {
         String pipelineId = (String)var2.next();
         PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
         RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
         if (this.manager.isRemotePipeline(pipelineId, "0")) {
            throw new PipelineException(ContainerError.CONTAINER_01101, new Object[]{"RESET_OFFSETS", pipelineId});
         }

         Runner runner = this.manager.getRunner(pipelineId, "0");
         runner.resetOffset(this.user);
      }

      return Response.ok().build();
   }

   @Path("/pipeline/{pipelineId}/metrics")
   @GET
   @ApiOperation(
      value = "Return Pipeline Metrics",
      response = MetricRegistryJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   public Response getMetrics(@PathParam("pipelineId") String pipelineId, @QueryParam("rev") @DefaultValue("0") String rev, @QueryParam("onlyIfExists") boolean onlyIfExists, @QueryParam("jobId") String jobId, @QueryParam("jobRunCount") String jobRunCount, @Context HttpServletRequest request) throws PipelineException {
      if (pipelineId != null && this.store.hasPipeline(pipelineId)) {
         PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
         RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
         Runner runner = this.manager.getRunner(pipelineId, rev);
         if (runner != null && runner.getState().getStatus().isActive()) {
            return Response.ok().type("application/json").entity(runner.getMetrics()).build();
         }

         if (runner != null) {
            LOG.debug("Status is " + runner.getState().getStatus());
         } else {
            LOG.debug("Runner is null");
         }
      }

      if (pipelineId != null && jobId != null && jobRunCount != null && ControlHubUtil.canReadJob(this.runtimeInfo, request, jobId)) {
         PipelineState pipelineState = this.manager.getPipelineStateFromRunHistory(jobId, jobRunCount);
         if (pipelineState != null) {
            return Response.ok().type("application/json").entity(pipelineState.getMetrics()).build();
         }
      }

      return Response.ok(null).build();
   }

   @Path("/pipeline/{pipelineId}/snapshot/{snapshotName}")
   @PUT
   @ApiOperation(
      value = "Capture Snapshot",
      authorizations = {@Authorization("basic")}
   )
   @RolesAllowed({"manager", "admin", "datacollector:manager", "datacollector:admin", "dpm-system"})
   public Response captureSnapshot(@PathParam("pipelineId") String pipelineId, @PathParam("snapshotName") String snapshotName, @QueryParam("snapshotLabel") String snapshotLabel, @QueryParam("rev") @DefaultValue("0") String rev, @QueryParam("batches") @DefaultValue("1") int batches, @QueryParam("batchSize") @DefaultValue("10") int batchSize, @QueryParam("startPipeline") @DefaultValue("false") boolean startPipeline, Map runtimeParameters) throws PipelineException, StageException {
      PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
      RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
      Runner runner = this.manager.getRunner(pipelineId, rev);
      if (startPipeline && runner != null) {
         runner.startAndCaptureSnapshot((new StartPipelineContextBuilder(this.user)).withRuntimeParameters(runtimeParameters).build(), snapshotName, snapshotLabel, batches, batchSize);
      } else {
         Utils.checkState(runner != null && runner.getState().getStatus() == PipelineStatus.RUNNING, "Pipeline doesn't exist or it is not running currently");
         runner.captureSnapshot(this.user, snapshotName, snapshotLabel, batches, batchSize);
      }

      return Response.ok().build();
   }

   @Path("/pipeline/{pipelineId}/snapshot/{snapshotName}")
   @POST
   @ApiOperation(
      value = "Update Snapshot Label",
      authorizations = {@Authorization("basic")}
   )
   @RolesAllowed({"manager", "admin", "datacollector:manager", "datacollector:admin", "dpm-system"})
   public Response updateSnapshotLabel(@PathParam("pipelineId") String pipelineId, @PathParam("snapshotName") String snapshotName, @QueryParam("snapshotLabel") String snapshotLabel, @QueryParam("rev") @DefaultValue("0") String rev) throws PipelineException {
      PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
      RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
      Runner runner = this.manager.getRunner(pipelineId, rev);
      runner.updateSnapshotLabel(snapshotName, snapshotLabel);
      return Response.ok().build();
   }

   @Path("/pipelines/snapshots")
   @GET
   @ApiOperation(
      value = "Returns all Snapshot Info",
      response = SnapshotInfoJson.class,
      responseContainer = "List",
      authorizations = {@Authorization("basic")}
   )
   @RolesAllowed({"manager", "creator", "admin", "datacollector:manager", "datacollector:creator", "datacollector:admin"})
   public Response getAllSnapshotsInfo() throws PipelineException {
      RestAPIUtils.injectPipelineInMDC("*");
      List snapshotInfoList = new ArrayList();
      Iterator var2 = this.manager.getPipelines().iterator();

      while(var2.hasNext()) {
         PipelineState pipelineState = (PipelineState)var2.next();
         if (!pipelineState.getExecutionMode().equals(ExecutionMode.EDGE)) {
            Runner runner = this.manager.getRunner(pipelineState.getPipelineId(), pipelineState.getRev());
            if (runner != null) {
               snapshotInfoList.addAll(runner.getSnapshotsInfo());
            }
         }
      }

      return Response.ok().type("application/json").entity(BeanHelper.wrapSnapshotInfoNewAPI((List)snapshotInfoList)).build();
   }

   @Path("/pipeline/{pipelineId}/snapshots")
   @GET
   @ApiOperation(
      value = "Returns Snapshot Info for the given pipeline",
      response = SnapshotInfoJson.class,
      responseContainer = "List",
      authorizations = {@Authorization("basic")}
   )
   @RolesAllowed({"manager", "creator", "admin", "datacollector:manager", "datacollector:creator", "datacollector:admin", "dpm-system"})
   public Response getSnapshotsInfo(@PathParam("pipelineId") String pipelineId, @QueryParam("rev") @DefaultValue("0") String rev, @QueryParam("jobId") String jobId, @QueryParam("jobRunCount") String jobRunCount, @Context HttpServletRequest request) throws PipelineException {
      if (pipelineId != null && this.store.hasPipeline(pipelineId)) {
         PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
         RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
         Runner runner = this.manager.getRunner(pipelineId, rev);
         if (runner != null) {
            return Response.ok().type("application/json").entity(BeanHelper.wrapSnapshotInfoNewAPI(runner.getSnapshotsInfo())).build();
         }
      } else if (pipelineId != null && jobId != null && jobRunCount != null && ControlHubUtil.canReadJob(this.runtimeInfo, request, jobId)) {
         return Response.ok().type("application/json").entity(BeanHelper.wrapSnapshotInfoNewAPI(this.snapshotStore.getSummaryForPipelineFromRunHistory(jobId, jobRunCount))).build();
      }

      return Response.noContent().build();
   }

   @Path("/pipeline/{pipelineId}/snapshot/{snapshotName}/status")
   @GET
   @ApiOperation(
      value = "Return Snapshot status",
      response = SnapshotInfoJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"manager", "admin", "datacollector:manager", "datacollector:admin", "dpm-system"})
   public Response getSnapshotStatus(@PathParam("pipelineId") String pipelineId, @PathParam("snapshotName") String snapshotName, @QueryParam("rev") @DefaultValue("0") String rev) throws PipelineException {
      PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
      RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
      Runner runner = this.manager.getRunner(pipelineId, rev);
      if (runner != null) {
         SnapshotInfoJson snapshot = BeanHelper.wrapSnapshotInfoNewAPI(runner.getSnapshot(snapshotName).getInfo());
         if (snapshot != null) {
            return Response.ok().type("application/json").entity(snapshot).build();
         }
      }

      return Response.status(Status.NOT_FOUND).build();
   }

   @Path("/pipeline/{pipelineId}/snapshot/{snapshotName}")
   @GET
   @ApiOperation(
      value = "Return Snapshot data",
      response = SnapshotDataJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"manager", "creator", "admin", "datacollector:manager", "datacollector:creator", "datacollector:admin", "dpm-system"})
   public Response getSnapshot(@PathParam("pipelineId") String pipelineId, @PathParam("snapshotName") String snapshotName, @QueryParam("rev") @DefaultValue("0") String rev, @QueryParam("attachment") @DefaultValue("false") Boolean attachment, @QueryParam("jobId") String jobId, @QueryParam("jobRunCount") String jobRunCount, @Context HttpServletRequest request) throws PipelineException {
      if (pipelineId != null && this.store.hasPipeline(pipelineId)) {
         PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
         RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
         Runner runner = this.manager.getRunner(pipelineId, rev);
         if (runner != null) {
            if (attachment) {
               String fileName = pipelineId + "_" + snapshotName;
               return Response.ok().header("Content-Disposition", "attachment; filename=\"" + fileName + ".json\"").type("application/json").entity(runner.getSnapshot(snapshotName).getOutput()).build();
            }

            return Response.ok().type("application/json").entity(runner.getSnapshot(snapshotName).getOutput()).build();
         }
      } else if (pipelineId != null && jobId != null && jobRunCount != null && ControlHubUtil.canReadJob(this.runtimeInfo, request, jobId)) {
         if (attachment) {
            String fileName = pipelineId + "_" + snapshotName;
            return Response.ok().header("Content-Disposition", "attachment; filename=\"" + fileName + ".json\"").type("application/json").entity(this.snapshotStore.getFromRunHistory(jobId, jobRunCount, snapshotName).getOutput()).build();
         }

         return Response.ok().type("application/json").entity(this.snapshotStore.getFromRunHistory(jobId, jobRunCount, snapshotName).getOutput()).build();
      }

      return Response.noContent().build();
   }

   @Path("/pipeline/{pipelineId}/snapshot/{snapshotName}")
   @DELETE
   @ApiOperation(
      value = "Delete Snapshot data",
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"manager", "admin", "datacollector:manager", "datacollector:admin", "dpm-system"})
   public Response deleteSnapshot(@PathParam("pipelineId") String pipelineId, @PathParam("snapshotName") String snapshotName, @QueryParam("rev") @DefaultValue("0") String rev, @QueryParam("jobId") String jobId, @QueryParam("jobRunCount") String jobRunCount, @Context HttpServletRequest request) throws PipelineException {
      if (pipelineId != null && this.store.hasPipeline(pipelineId)) {
         PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
         RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
         Runner runner = this.manager.getRunner(pipelineId, rev);
         if (runner != null) {
            runner.deleteSnapshot(snapshotName);
         }
      } else if (pipelineId != null && jobId != null && jobRunCount != null && ControlHubUtil.canReadJob(this.runtimeInfo, request, jobId)) {
         this.snapshotStore.deleteSnapshotFromRunHistory(jobId, jobRunCount, snapshotName);
      }

      return Response.ok().build();
   }

   @Path("/pipeline/{pipelineId}/history")
   @DELETE
   @ApiOperation(
      value = "Delete history by pipeline name",
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"manager", "admin", "datacollector:manager", "datacollector:admin", "dpm-system"})
   public Response deleteHistory(@PathParam("pipelineId") String pipelineId, @QueryParam("rev") @DefaultValue("0") String rev) throws PipelineException {
      PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
      RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
      if (this.manager.isRemotePipeline(pipelineId, rev)) {
         throw new PipelineException(ContainerError.CONTAINER_01101, new Object[]{"DELETE_HISTORY", pipelineId});
      } else {
         Runner runner = this.manager.getRunner(pipelineId, rev);
         if (runner != null) {
            runner.deleteHistory();
         }

         return Response.ok().build();
      }
   }

   @Path("/pipeline/{pipelineId}/errorRecords")
   @GET
   @ApiOperation(
      value = "Returns error records by stage instance name and size",
      response = RecordJson.class,
      responseContainer = "List",
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   @RolesAllowed({"manager", "admin", "datacollector:manager", "datacollector:admin", "dpm-system"})
   public Response getErrorRecords(@PathParam("pipelineId") String pipelineId, @QueryParam("rev") @DefaultValue("0") String rev, @QueryParam("stageInstanceName") @DefaultValue("") String stageInstanceName, @QueryParam("size") @DefaultValue("10") int size, @QueryParam("edge") boolean edge, @QueryParam("onlyIfExists") boolean onlyIfExists) throws PipelineException {
      try {
         PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
         RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
         size = size > 100 ? 100 : size;
         if (edge) {
            PipelineConfiguration pipelineConfiguration = this.store.load(pipelineId, "0");
            Config edgeHttpUrlConfig = pipelineConfiguration.getConfiguration("edgeHttpUrl");
            if (edgeHttpUrlConfig != null) {
               Map params = new HashMap();
               params.put("stageInstanceName", stageInstanceName);
               params.put("size", size);
               return EdgeUtil.proxyRequestGET((String)edgeHttpUrlConfig.getValue(), "/rest/v1/pipeline/" + pipelineId + "/errorRecords", params);
            }
         }

         Runner runner = this.manager.getRunner(pipelineId, rev);
         if (runner != null) {
            return Response.ok().type("application/json").entity(BeanHelper.wrapRecords(runner.getErrorRecords(stageInstanceName, size))).build();
         }
      } catch (PipelineException var11) {
         if (onlyIfExists && ContainerError.CONTAINER_0200.equals(var11.getErrorCode())) {
            return Response.ok(null).build();
         }

         throw var11;
      }

      return Response.noContent().build();
   }

   @Path("/pipeline/{pipelineId}/errorMessages")
   @GET
   @ApiOperation(
      value = "Returns error messages by stage instance name and size",
      response = ErrorMessageJson.class,
      responseContainer = "List",
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"manager", "admin", "datacollector:manager", "datacollector:admin", "dpm-system"})
   public Response getErrorMessages(@PathParam("pipelineId") String pipelineId, @QueryParam("rev") @DefaultValue("0") String rev, @QueryParam("stageInstanceName") @DefaultValue("") String stageInstanceName, @QueryParam("size") @DefaultValue("10") int size, @QueryParam("edge") boolean edge, @QueryParam("onlyIfExists") boolean onlyIfExists) throws PipelineException {
      try {
         PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
         RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
         size = size > 100 ? 100 : size;
         if (edge) {
            PipelineConfiguration pipelineConfiguration = this.store.load(pipelineId, "0");
            Config edgeHttpUrlConfig = pipelineConfiguration.getConfiguration("edgeHttpUrl");
            if (edgeHttpUrlConfig != null) {
               Map params = new HashMap();
               params.put("stageInstanceName", stageInstanceName);
               params.put("size", size);
               return EdgeUtil.proxyRequestGET((String)edgeHttpUrlConfig.getValue(), "/rest/v1/pipeline/" + pipelineId + "/errorMessages", params);
            }
         }

         Runner runner = this.manager.getRunner(pipelineId, rev);
         if (runner != null) {
            return Response.ok().type("application/json").entity(BeanHelper.wrapErrorMessages(runner.getErrorMessages(stageInstanceName, size))).build();
         }
      } catch (PipelineException var11) {
         if (onlyIfExists && ContainerError.CONTAINER_0200.equals(var11.getErrorCode())) {
            return Response.ok(null).build();
         }

         throw var11;
      }

      return Response.noContent().build();
   }

   @Path("/pipeline/{pipelineId}/history")
   @GET
   @ApiOperation(
      value = "Find history by pipeline name",
      response = PipelineStateJson.class,
      responseContainer = "List",
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   public Response getHistory(@PathParam("pipelineId") String name, @QueryParam("rev") @DefaultValue("0") String rev, @QueryParam("fromBeginning") @DefaultValue("false") boolean fromBeginning) throws PipelineException {
      PipelineInfo pipelineInfo = this.store.getInfo(name);
      RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
      Runner runner = this.manager.getRunner(name, rev);
      return runner != null ? Response.ok().type("application/json").entity(BeanHelper.wrapPipelineStatesNewAPI(runner.getHistory(), false)).build() : Response.noContent().build();
   }

   @Path("/pipeline/{pipelineId}/sampledRecords")
   @GET
   @ApiOperation(
      value = "Returns Sampled records by sample ID and size",
      response = SampledRecordJson.class,
      responseContainer = "List",
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"manager", "admin", "datacollector:manager", "datacollector:admin", "dpm-system"})
   public Response getSampledRecords(@PathParam("pipelineId") String pipelineId, @QueryParam("rev") @DefaultValue("0") String rev, @QueryParam("sampleId") String sampleId, @QueryParam("sampleSize") @DefaultValue("10") int sampleSize) throws PipelineException {
      PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
      RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
      sampleSize = sampleSize > 100 ? 100 : sampleSize;
      Runner runner = this.manager.getRunner(pipelineId, rev);
      return runner != null ? Response.ok().type("application/json").entity(BeanHelper.wrapSampledRecords(runner.getSampledRecords(sampleId, sampleSize))).build() : Response.noContent().build();
   }

   @Path("/pipelines/alerts")
   @GET
   @ApiOperation(
      value = "Returns alerts triggered for all pipelines",
      response = AlertInfoJson.class,
      responseContainer = "List",
      authorizations = {@Authorization("basic")}
   )
   @PermitAll
   public Response getAllAlerts() throws PipelineException {
      RestAPIUtils.injectPipelineInMDC("*");
      List alertInfoList = new ArrayList();
      if (this.store.getPipelines().size() < 100) {
         Iterator var2 = this.manager.getPipelines().iterator();

         while(var2.hasNext()) {
            PipelineState pipelineState = (PipelineState)var2.next();
            if (pipelineState.getExecutionMode() != ExecutionMode.EDGE) {
               Runner runner = this.manager.getRunner(pipelineState.getPipelineId(), pipelineState.getRev());
               if (runner != null && runner.getState().getStatus().isActive()) {
                  alertInfoList.addAll(runner.getAlerts());
               }
            }
         }
      }

      return Response.ok().type("application/json").entity(BeanHelper.wrapAlertInfoList(alertInfoList)).build();
   }

   @Path("/pipeline/{pipelineId}/alerts")
   @DELETE
   @ApiOperation(
      value = "Delete alert by Pipeline name, revision and Alert ID",
      response = Boolean.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"manager", "admin", "datacollector:manager", "datacollector:admin", "dpm-system"})
   public Response deleteAlert(@PathParam("pipelineId") String pipelineId, @QueryParam("rev") @DefaultValue("0") String rev, @QueryParam("alertId") String alertId) throws PipelineException {
      PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
      RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
      return Response.ok().type("application/json").entity(this.manager.getRunner(pipelineId, rev).deleteAlert(alertId)).build();
   }
}
