package com.streamsets.datacollector.restapi;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.google.common.collect.ImmutableMap;
import com.streamsets.datacollector.blobstore.BlobStoreTask;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.dynamicpreview.DynamicPreviewConstants;
import com.streamsets.datacollector.dynamicpreview.DynamicPreviewRequestJson;
import com.streamsets.datacollector.dynamicpreview.DynamicPreviewType;
import com.streamsets.datacollector.event.binding.MessagingDtoJsonMapper;
import com.streamsets.datacollector.event.binding.MessagingJsonToFromDto;
import com.streamsets.datacollector.event.dto.EventType;
import com.streamsets.datacollector.event.dto.PipelinePreviewEvent;
import com.streamsets.datacollector.event.handler.EventHandlerTask;
import com.streamsets.datacollector.event.handler.remote.RemoteDataCollectorResult;
import com.streamsets.datacollector.event.json.DynamicPreviewEventJson;
import com.streamsets.datacollector.event.json.EventJson;
import com.streamsets.datacollector.event.json.customdeserializer.DynamicPreviewEventDeserializer;
import com.streamsets.datacollector.execution.AclManager;
import com.streamsets.datacollector.execution.Manager;
import com.streamsets.datacollector.execution.PreviewOutput;
import com.streamsets.datacollector.execution.PreviewStatus;
import com.streamsets.datacollector.execution.Previewer;
import com.streamsets.datacollector.execution.RawPreview;
import com.streamsets.datacollector.execution.preview.common.PreviewError;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.main.UserGroupManager;
import com.streamsets.datacollector.restapi.bean.*;
import com.streamsets.datacollector.restapi.connection.ConnectionVerifierDynamicPreviewHelper;
import com.streamsets.datacollector.runner.PipelineRuntimeException;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.store.AclStoreTask;
import com.streamsets.datacollector.store.PipelineInfo;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.util.EdgeUtil;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.lib.security.http.ForbiddenException;
import com.streamsets.lib.security.http.RemoteSSOService;
import com.streamsets.lib.security.http.RestClient;
import com.streamsets.lib.security.http.SSOPrincipal;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import io.swagger.annotations.Authorization;
import java.io.IOException;
import java.security.Principal;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.security.DenyAll;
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
import javax.ws.rs.core.MultivaluedMap;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriInfo;
import javax.ws.rs.core.Response.Status;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Path("/v1")
@Api("preview")
@DenyAll
@RequiresCredentialsDeployed
public class PreviewResource {
   private static final Logger LOG = LoggerFactory.getLogger(PreviewResource.class);
   public static final String MAX_BATCH_SIZE_KEY = "preview.maxBatchSize";
   public static final int MAX_BATCH_SIZE_DEFAULT = 1000;
   public static final String MAX_BATCHES_KEY = "preview.maxBatches";
   public static final int MAX_BATCHES_DEFAULT = 10;
   private static final List DYNAMIC_PREVIEW_ALLOWED_ROLES_CLASSIFICATION = Arrays.asList("classification:admin", "sys-admin", "org-admin");
   private static final int DYNAMIC_PREVIEW_MAX_COUNT = 100;
   private final Manager manager;
   private final PipelineStoreTask store;
   private final Configuration configuration;
   private final String user;
   private final EventHandlerTask eventHandlerTask;
   private final PipelineStoreTask pipelineStoreTask;
   private final StageLibraryTask stageLibraryTask;
   private final BlobStoreTask blobStoreTask;
   private final RuntimeInfo runtimeInfo;
   private final UserJson currentUser;
   private static final ObjectMapper DYNAMIC_PREVIEW_REQUEST_OBJECT_MAPPER = new ObjectMapper();

   @Inject
   public PreviewResource(Manager manager, Configuration configuration, Principal principal, PipelineStoreTask store, AclStoreTask aclStore, RuntimeInfo runtimeInfo, UserGroupManager userGroupManager, EventHandlerTask eventHandlerTask, PipelineStoreTask pipelineStoreTask, BlobStoreTask blobStoreTask, StageLibraryTask stageLibraryTask) {
      this.configuration = configuration;
      this.user = principal.getName();
      this.store = store;
      this.eventHandlerTask = eventHandlerTask;
      this.pipelineStoreTask = pipelineStoreTask;
      this.blobStoreTask = blobStoreTask;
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

   @Path("/pipeline/{pipelineId}/preview")
   @POST
   @ApiOperation(
      value = "Run Pipeline preview",
      response = PreviewInfoJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @Consumes({"application/json"})
   @RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin", "manager", "datacollector:manager", "dpm-system"})
   public Response previewWithOverride(@PathParam("pipelineId") String pipelineId, @QueryParam("rev") String rev, @QueryParam("batchSize") @DefaultValue("2147483647") int batchSize, @QueryParam("batches") @DefaultValue("1") int batches, @QueryParam("skipTargets") @DefaultValue("true") boolean skipTargets, @QueryParam("skipLifecycleEvents") @DefaultValue("true") boolean skipLifecycleEvents, @QueryParam("endStage") String endStageInstanceName, @QueryParam("timeout") @DefaultValue("2000") long timeout, @QueryParam("edge") @DefaultValue("false") boolean edge, @QueryParam("testOrigin") @DefaultValue("false") boolean testOrigin, @QueryParam("remote") @DefaultValue("false") boolean remote, @QueryParam("onlySchema") @DefaultValue("false") boolean onlySchema, @ApiParam(name = "stageOutputsToOverrideJson",required = true) List<StageOutputJson> stageOutputsToOverrideJson) throws PipelineException {
      if (stageOutputsToOverrideJson == null) {
         stageOutputsToOverrideJson = Collections.emptyList();
      }

      if (edge) {
         PipelineConfiguration pipelineConfiguration = this.store.load(pipelineId, "0");
         Config edgeHttpUrlConfig = pipelineConfiguration.getConfiguration("edgeHttpUrl");
         if (edgeHttpUrlConfig != null) {
            EdgeUtil.publishEdgePipeline(pipelineConfiguration, null);
            Map params = new HashMap();
            params.put("bathces", batches);
            params.put("batchSize", batchSize);
            params.put("skipTargets", skipTargets);
            params.put("endStage", endStageInstanceName);
            params.put("timeout", timeout);
            params.put("testOrigin", testOrigin);
            return EdgeUtil.proxyRequestPOST((String)edgeHttpUrlConfig.getValue(), "/rest/v1/pipeline/" + pipelineId + "/preview", params, stageOutputsToOverrideJson);
         }
      }

      return this.startPreviewer(pipelineId, rev, batchSize, batches, skipTargets, skipLifecycleEvents, endStageInstanceName, timeout, testOrigin, remote, onlySchema, stageOutputsToOverrideJson);
   }

   private Response startPreviewer(String pipelineId, String rev, int batchSize, int batches, boolean skipTargets, boolean skipLifecycleEvents, String endStageInstanceName, long timeout, boolean testOrigin, boolean remote, boolean onlySchema, List stageOutputsToOverrideJson) throws PipelineException {
      PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
      RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
      int maxBatchSize = this.configuration.get("preview.maxBatchSize", 1000);
      batchSize = Math.min(maxBatchSize, batchSize);
      int maxBatches = this.configuration.get("preview.maxBatches", 10);
      batches = Math.min(maxBatches, batches);
      Previewer previewer = this.manager.createPreviewer(this.user, pipelineId, rev, Collections.emptyList(), (p) -> {
         return null;
      }, remote, onlySchema, new HashMap());

      try {
         previewer.start(batches, batchSize, skipTargets, skipLifecycleEvents, endStageInstanceName, BeanHelper.unwrapStageOutput(stageOutputsToOverrideJson), timeout, testOrigin);
         PreviewInfoJson previewInfoJson = new PreviewInfoJson(previewer.getId(), previewer.getStatus(), pipelineId, previewer.getAttributes());
         return Response.ok().type("application/json").entity(previewInfoJson).build();
      } catch (PipelineRuntimeException var19) {
         if (var19.getErrorCode() == ContainerError.CONTAINER_0165) {
            return Response.status(Status.BAD_REQUEST).type("application/json").entity(BeanHelper.wrapIssues(var19.getIssues())).build();
         } else {
            throw var19;
         }
      }
   }

   @Path("/pipeline/dynamicPreview")
   @POST
   @ApiOperation(
      value = "Run dynamic pipeline preview",
      response = PreviewInfoJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @Consumes({"application/json"})
   @RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin", "manager", "datacollector:manager"})
   public Response initiateDynamicPreview(@ApiParam(name = "dynamicPreviewRequest",required = true) DynamicPreviewRequestWithOverridesJson dynamicPreviewWithOverridesRequest) throws StageException, IOException {
      Utils.checkNotNull(dynamicPreviewWithOverridesRequest, "dynamicPreviewWithOverridesRequest");
      DynamicPreviewRequestJson dynamicPreviewRequest = dynamicPreviewWithOverridesRequest.getDynamicPreviewRequestJson();
      Utils.checkNotNull(dynamicPreviewRequest, "dynamicPreviewRequestJson");
      this.checkDynamicPreviewPermissions(dynamicPreviewRequest);
      String orgId = StringUtils.substringAfterLast(this.currentUser.getName(), "@");
      Map params = dynamicPreviewRequest.getParameters();
      params.put(DynamicPreviewConstants.REQUESTING_USER_ID_PARAMETER, this.currentUser.getName());
      params.put(DynamicPreviewConstants.REQUESTING_USER_ORG_ID_PARAMETER, orgId);
      dynamicPreviewRequest.setStageOutputsToOverrideJsonText(ObjectMapperFactory.get().writeValueAsString(dynamicPreviewWithOverridesRequest.getStageOutputsToOverrideJson()));
      Map connections = new HashMap();
      DynamicPreviewEventJson dynamicPreviewEvent;
      String generatedPipelineId;
      if (DynamicPreviewType.CONNECTION_VERIFIER == dynamicPreviewRequest.getType()) {
         ConnectionVerifierDynamicPreviewHelper verifierHelper = new ConnectionVerifierDynamicPreviewHelper(this.stageLibraryTask);
         ConnectionDefinitionPreviewJson connection = verifierHelper.getConnectionPreviewJson(dynamicPreviewRequest);
         PipelineEnvelopeJson verifierPipeline = verifierHelper.getVerifierDynamicPreviewPipeline(connection);
         dynamicPreviewEvent = verifierHelper.getVerifierDynamicPreviewEvent(verifierPipeline, dynamicPreviewRequest, this.currentUser);
         connections = verifierHelper.getVerifierConfigurationJson(connection);
      } else {
         generatedPipelineId = RemoteSSOService.getValidURL(this.configuration.get("dpm.base.url", "http://localhost:18631"));
         dynamicPreviewEvent = this.getDynamicPreviewEvent(generatedPipelineId, "/dynamic_preview/rest/v2/dynamic_preview/createDynamicPreviewEvent", this.runtimeInfo.getAppAuthToken(), this.runtimeInfo.getId(), dynamicPreviewRequest);
      }

      try {
         generatedPipelineId = this.handlePreviewEvents("before", dynamicPreviewEvent.getBeforeActionsEventTypeIds(), dynamicPreviewEvent.getBeforeActions(), (Map)connections);
      } catch (IOException var13) {
         throw new StageException(PreviewError.PREVIEW_0101, new Object[]{"before", var13.getMessage(), var13});
      }

      if (generatedPipelineId == null) {
         throw new StageException(PreviewError.PREVIEW_0103, new Object[0]);
      } else {
         PipelinePreviewEvent previewEvent = MessagingDtoJsonMapper.INSTANCE.asPipelinePreviewEventDto(dynamicPreviewEvent.getPreviewEvent());
         previewEvent.setAfterActionsFunction((p) -> {
            LOG.debug("Running after actions for dynamic preview");

            try {
               this.handlePreviewEvents("after", dynamicPreviewEvent.getAfterActionsEventTypeIds(), dynamicPreviewEvent.getAfterActions(), new HashMap());
            } catch (IOException var4) {
               LOG.error("IOException attempting to handle after actions for dynamic preview: {}", var4.getMessage(), var4);
            }

            return null;
         });
         RemoteDataCollectorResult previewEventResult = this.eventHandlerTask.handleLocalEvent(previewEvent, EventType.fromValue(dynamicPreviewEvent.getPreviewEventTypeId()), (Map)connections);
         if (previewEventResult.getImmediateResult() == null) {
            throw new StageException(PreviewError.PREVIEW_0102, new Object[0]);
         } else {
            String previewerId = (String)previewEventResult.getImmediateResult();
            Previewer previewer = this.manager.getPreviewer(previewerId);
            if (previewer == null) {
               throw new StageException(PreviewError.PREVIEW_0105, new Object[0]);
            } else {
               PreviewInfoJson previewInfoJson = new PreviewInfoJson(previewer.getId(), previewer.getStatus(), generatedPipelineId, previewer.getAttributes());
               return Response.ok().type("application/json").entity(previewInfoJson).build();
            }
         }
      }
   }

   private void checkDynamicPreviewPermissions(DynamicPreviewRequestJson dynamicPreviewRequest) {
      switch (dynamicPreviewRequest.getType()) {
         case CLASSIFICATION_CATALOG:
            if (!CollectionUtils.containsAny(this.currentUser.getRoles(), DYNAMIC_PREVIEW_ALLOWED_ROLES_CLASSIFICATION)) {
               throw new ForbiddenException(Collections.singletonMap("message", String.format("User did not have any roles that would allow performing %s type dynamic preview", DynamicPreviewType.CLASSIFICATION_CATALOG.name())));
            }
         case PROTECTION_POLICY:
         case CONNECTION_VERIFIER:
         default:
      }
   }

   private @NotNull DynamicPreviewEventJson getDynamicPreviewEvent(String schBaseUrl, String requestPath, String appAuthToken, String componentId, DynamicPreviewRequestJson requestJson) throws IOException {
      RestClient dynamicPreviewAppClient = RestClient.builder(schBaseUrl).json(true).appAuthToken(appAuthToken).componentId(componentId).csrf(true).jsonMapper(DYNAMIC_PREVIEW_REQUEST_OBJECT_MAPPER).build(requestPath);
      RestClient.Response response = dynamicPreviewAppClient.post(requestJson);
      if (response.haveData() && response.successful()) {
         return (DynamicPreviewEventJson)response.getData(DynamicPreviewEventJson.class);
      } else {
         String errorBody = StringUtils.join(new Map[]{response.getError()});
         LOG.error("Error trying to get DynamicPreviewEventJson; status {}, error: {}", response.getStatus(), errorBody);
         throw new StageException(PreviewError.PREVIEW_0104, new Object[]{errorBody});
      }
   }

   private String handlePreviewEvents(String kind, List eventTypeIds, List events, Map connections) throws IOException {
      String generatedPipelineId = null;
      if (eventTypeIds == null && events == null) {
         LOG.debug("Null {} events; nothing to do", kind);
         return null;
      } else if (eventTypeIds.size() != events.size()) {
         throw new IllegalArgumentException(String.format("Length of type IDs (%d) did not match length of events (%d); cannot process %s events in dynamic preview", eventTypeIds.size(), events.size(), kind));
      } else {
         for(int i = 0; i < eventTypeIds.size(); ++i) {
            int eventTypeId = (Integer)eventTypeIds.get(i);
            EventType eventType = EventType.fromValue(eventTypeId);
            RemoteDataCollectorResult result = this.eventHandlerTask.handleLocalEvent(MessagingJsonToFromDto.INSTANCE.asDto((EventJson)events.get(i), eventTypeId), eventType, connections);
            if (eventType == EventType.SAVE_PIPELINE && result.getImmediateResult() != null) {
               generatedPipelineId = (String)result.getImmediateResult();
            }
         }

         return generatedPipelineId;
      }
   }

   @Path("/pipeline/{pipelineId}/preview/{previewerId}/status")
   @GET
   @ApiOperation(
      value = "Return Preview status by previewer ID",
      response = PreviewInfoJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin", "manager", "datacollector:manager", "dpm-system"})
   public Response getPreviewStatus(@PathParam("pipelineId") String pipelineId, @PathParam("previewerId") String previewerId, @QueryParam("edge") @DefaultValue("false") boolean edge) throws PipelineException {
      if (edge) {
         PipelineConfiguration pipelineConfiguration = this.store.load(pipelineId, "0");
         Config edgeHttpUrlConfig = pipelineConfiguration.getConfiguration("edgeHttpUrl");
         if (edgeHttpUrlConfig != null) {
            return EdgeUtil.proxyRequestGET((String)edgeHttpUrlConfig.getValue(), "/rest/v1/pipeline/" + pipelineId + "/preview/" + previewerId + "/status", Collections.emptyMap());
         }
      }

      Previewer previewer = this.manager.getPreviewer(previewerId);
      if (previewer == null) {
         return Response.status(Status.NOT_FOUND).entity("Cannot find previewer with id " + previewerId).build();
      } else {
         PipelineInfo pipelineInfo = this.store.getInfo(previewer.getName());
         RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
         PreviewInfoJson previewInfoJson = new PreviewInfoJson(previewer.getId(), previewer.getStatus(), pipelineId, previewer.getAttributes());
         return Response.ok().type("application/json").entity(previewInfoJson).build();
      }
   }

   @Path("/pipeline/{pipelineId}/preview/{previewerId}")
   @GET
   @ApiOperation(
      value = "Return Preview Data by previewer ID",
      response = PreviewOutputJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin", "manager", "datacollector:manager", "dpm-system"})
   public Response getPreviewData(@PathParam("pipelineId") String pipelineId, @PathParam("previewerId") String previewerId, @QueryParam("edge") @DefaultValue("false") boolean edge) throws PipelineException {
      if (edge) {
         PipelineConfiguration pipelineConfiguration = this.store.load(pipelineId, "0");
         Config edgeHttpUrlConfig = pipelineConfiguration.getConfiguration("edgeHttpUrl");
         if (edgeHttpUrlConfig != null) {
            return EdgeUtil.proxyRequestGET((String)edgeHttpUrlConfig.getValue(), "/rest/v1/pipeline/" + pipelineId + "/preview/" + previewerId, Collections.emptyMap());
         }
      }

      Previewer previewer = this.manager.getPreviewer(previewerId);
      if (previewer == null) {
         return Response.status(Status.NOT_FOUND).entity("Cannot find previewer with id " + previewerId).build();
      } else {
         PipelineInfo pipelineInfo = this.store.getInfo(previewer.getName());
         RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
         PreviewOutput previewOutput = previewer.getOutput();
         return Response.ok().type("application/json").entity(BeanHelper.wrapPreviewOutput(previewOutput)).build();
      }
   }

   @Path("/pipeline/{pipelineId}/preview/{previewerId}")
   @DELETE
   @ApiOperation(
      value = "Stop Preview by previewer ID",
      response = PreviewInfoJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin", "manager", "datacollector:manager", "dpm-system"})
   public Response stopPreview(@PathParam("pipelineId") String pipelineId, @PathParam("previewerId") String previewerId, @QueryParam("edge") @DefaultValue("false") boolean edge) throws PipelineException {
      if (edge) {
         PipelineConfiguration pipelineConfiguration = this.store.load(pipelineId, "0");
         Config edgeHttpUrlConfig = pipelineConfiguration.getConfiguration("edgeHttpUrl");
         if (edgeHttpUrlConfig != null) {
            return EdgeUtil.proxyRequestDELETE((String)edgeHttpUrlConfig.getValue(), "/rest/v1/pipeline/" + pipelineId + "/preview/" + previewerId, Collections.emptyMap());
         }
      }

      Previewer previewer = this.manager.getPreviewer(previewerId);
      if (previewer == null) {
         return Response.status(Status.NOT_FOUND).entity("Cannot find previewer with id " + previewerId).build();
      } else {
         PipelineInfo pipelineInfo = this.store.getInfo(previewer.getName());
         RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
         previewer.stop();
         PreviewInfoJson previewInfoJson = new PreviewInfoJson(previewer.getId(), previewer.getStatus(), pipelineId, previewer.getAttributes());
         return Response.ok().type("application/json").entity(previewInfoJson).build();
      }
   }

   @Path("/pipeline/{pipelineId}/rawSourcePreview")
   @GET
   @ApiOperation(
      value = "Get raw source preview data for pipeline name and revision",
      response = RawPreview.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin", "manager", "datacollector:manager", "dpm-system"})
   public Response rawSourcePreview(@PathParam("pipelineId") String pipelineId, @QueryParam("rev") String rev, @Context UriInfo uriInfo) throws PipelineException {
      PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
      RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
      MultivaluedMap previewParams = uriInfo.getQueryParameters();
      Previewer previewer = this.manager.createPreviewer(this.user, pipelineId, rev, Collections.emptyList(), (p) -> {
         return null;
      }, false, false, new HashMap());
      RawPreview rawPreview = previewer.getRawSource(4096, previewParams);
      return Response.ok().type("application/json").entity(rawPreview).build();
   }

   @Path("/pipeline/{pipelineId}/validate")
   @GET
   @ApiOperation(
      value = "Validate pipeline configuration and return validation status and issues",
      response = PreviewInfoJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"creator", "manager", "admin", "datacollector:creator", "datacollector:manager", "datacollector:admin", "dpm-system"})
   public Response validateConfigs(@PathParam("pipelineId") String pipelineId, @QueryParam("rev") String rev, @QueryParam("timeout") @DefaultValue("2000") long timeout, @QueryParam("edge") @DefaultValue("false") boolean edge, @QueryParam("remote") @DefaultValue("false") boolean remote) throws PipelineException {
      if (edge) {
         PipelineConfiguration pipelineConfiguration = this.store.load(pipelineId, "0");
         Config edgeHttpUrlConfig = pipelineConfiguration.getConfiguration("edgeHttpUrl");
         if (edgeHttpUrlConfig != null) {
            EdgeUtil.publishEdgePipeline(pipelineConfiguration, null);
            return EdgeUtil.proxyRequestGET((String)edgeHttpUrlConfig.getValue(), "/rest/v1/pipeline/" + pipelineId + "/validate", ImmutableMap.of("timeout", timeout));
         }
      }

      PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
      RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());

      try {
         Previewer previewer = this.manager.createPreviewer(this.user, pipelineId, rev, Collections.emptyList(), (p) -> {
            return null;
         }, remote, false, new HashMap());
         previewer.validateConfigs(timeout);
         PreviewStatus previewStatus = previewer.getStatus();
         if (previewStatus == null) {
            previewStatus = PreviewStatus.VALIDATING;
         }

         PreviewInfoJson previewInfoJson = new PreviewInfoJson(previewer.getId(), previewStatus, pipelineId, previewer.getAttributes());
         return Response.ok().type("application/json").entity(previewInfoJson).build();
      } catch (PipelineRuntimeException var11) {
         if (var11.getErrorCode() == ContainerError.CONTAINER_0165) {
            return Response.status(Status.BAD_REQUEST).type("application/json").entity(BeanHelper.wrapIssues(var11.getIssues())).build();
         } else {
            throw var11;
         }
      }
   }

   static {
      SimpleModule module = new SimpleModule();
      module.addDeserializer(DynamicPreviewEventJson.class, new DynamicPreviewEventDeserializer());
      DYNAMIC_PREVIEW_REQUEST_OBJECT_MAPPER.registerModule(module);
   }
}
