package com.streamsets.datacollector.restapi;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.base.Strings;
import com.google.common.collect.Collections2;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.streamsets.datacollector.activation.Activation;
import com.streamsets.datacollector.config.DetachedConnectionConfiguration;
import com.streamsets.datacollector.config.DetachedStageConfiguration;
import com.streamsets.datacollector.config.MetricElement;
import com.streamsets.datacollector.config.MetricType;
import com.streamsets.datacollector.config.MetricsRuleDefinition;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.PipelineFragmentConfiguration;
import com.streamsets.datacollector.config.RuleDefinitions;
import com.streamsets.datacollector.config.StageConfiguration;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.creation.PipelineConfigBean;
import com.streamsets.datacollector.credential.CredentialStoresTask;
import com.streamsets.datacollector.execution.Manager;
import com.streamsets.datacollector.execution.PipelineState;
import com.streamsets.datacollector.execution.PipelineStatus;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.main.UserGroupManager;
import com.streamsets.datacollector.masking.PIIMasker;
import com.streamsets.datacollector.restapi.bean.AddLabelsRequestJson;
import com.streamsets.datacollector.restapi.bean.BeanHelper;
import com.streamsets.datacollector.restapi.bean.DetachedConnectionConfigurationJson;
import com.streamsets.datacollector.restapi.bean.DetachedStageConfigurationJson;
import com.streamsets.datacollector.restapi.bean.MultiStatusResponseJson;
import com.streamsets.datacollector.restapi.bean.PipelineConfigurationJson;
import com.streamsets.datacollector.restapi.bean.PipelineEnvelopeJson;
import com.streamsets.datacollector.restapi.bean.PipelineFragmentConfigurationJson;
import com.streamsets.datacollector.restapi.bean.PipelineFragmentEnvelopeJson;
import com.streamsets.datacollector.restapi.bean.PipelineInfoJson;
import com.streamsets.datacollector.restapi.bean.RuleDefinitionsJson;
import com.streamsets.datacollector.restapi.bean.UserJson;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.store.AclStoreTask;
import com.streamsets.datacollector.store.PipelineInfo;
import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.store.impl.AclPipelineStoreTask;
import com.streamsets.datacollector.util.ActivationUtil;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.util.EdgeUtil;
import com.streamsets.datacollector.util.PipelineConfigurationUtil;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.datacollector.validation.DetachedConnectionValidator;
import com.streamsets.datacollector.validation.DetachedStageValidator;
import com.streamsets.datacollector.validation.PipelineConfigurationValidator;
import com.streamsets.datacollector.validation.PipelineFragmentConfigurationValidator;
import com.streamsets.datacollector.validation.RuleDefinitionValidator;
import com.streamsets.lib.security.http.SSOPrincipal;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.impl.Utils;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import io.swagger.annotations.Authorization;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.security.Principal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import javax.annotation.security.DenyAll;
import javax.annotation.security.PermitAll;
import javax.annotation.security.RolesAllowed;
import javax.inject.Inject;
import javax.validation.constraints.NotNull;
import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.DefaultValue;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.PUT;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.SecurityContext;
import javax.ws.rs.core.StreamingOutput;
import javax.ws.rs.core.UriBuilder;
import javax.ws.rs.core.Response.Status;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.io.IOUtils;
import org.glassfish.jersey.media.multipart.FormDataParam;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Path("/v1")
@Api("store")
@DenyAll
@RequiresCredentialsDeployed
public class PipelineStoreResource {
   private static final String HIGH_BAD_RECORDS_ID = "badRecordsAlertID";
   private static final String HIGH_BAD_RECORDS_TEXT = "High incidence of Error Records";
   private static final String HIGH_BAD_RECORDS_METRIC_ID = "pipeline.batchErrorRecords.counter";
   private static final String HIGH_BAD_RECORDS_CONDITION = "${value() > 100}";
   private static final String HIGH_STAGE_ERRORS_ID = "stageErrorAlertID";
   private static final String HIGH_STAGE_ERRORS_TEXT = "High incidence of Stage Errors";
   private static final String HIGH_STAGE_ERRORS_METRIC_ID = "pipeline.batchErrorMessages.counter";
   private static final String HIGH_STAGE_ERRORS_CONDITION = "${value() > 100}";
   private static final String PIPELINE_IDLE_ID = "idleGaugeID";
   private static final String PIPELINE_IDLE_TEXT = "Pipeline is Idle";
   private static final String PIPELINE_IDLE_METRIC_ID = "RuntimeStatsGauge.gauge";
   private static final String PIPELINE_IDLE_CONDITION = "${time:now() - value() > 120000}";
   private static final String BATCH_TIME_ID = "batchTimeAlertID";
   private static final String BATCH_TIME_TEXT = "Batch taking more time to process";
   private static final String BATCH_TIME_METRIC_ID = "RuntimeStatsGauge.gauge";
   private static final String BATCH_TIME_CONDITION = "${value() > 200}";
   private static final String DPM_PIPELINE_ID = "dpm.pipeline.id";
   private static final String DATA_COLLECTOR_EDGE = "DATA_COLLECTOR_EDGE";
   private static final String STREAMING_MODE = "STREAMING";
   private static final String MICROSERVICE = "MICROSERVICE";
   private static final String SYSTEM_ALL_PIPELINES = "system:allPipelines";
   private static final String SYSTEM_SAMPLE_PIPELINES = "system:samplePipelines";
   private static final String SYSTEM_EDGE_PIPELINES = "system:edgePipelines";
   private static final String SYSTEM_MICROSERVICE_PIPELINES = "system:microServicePipelines";
   private static final String SYSTEM_PUBLISHED_PIPELINES = "system:publishedPipelines";
   private static final String SYSTEM_DPM_CONTROLLED_PIPELINES = "system:dpmControlledPipelines";
   private static final String SYSTEM_LOCAL_PIPELINES = "system:localPipelines";
   private static final String SYSTEM_RUNNING_PIPELINES = "system:runningPipelines";
   private static final String SYSTEM_NON_RUNNING_PIPELINES = "system:nonRunningPipelines";
   private static final String SYSTEM_INVALID_PIPELINES = "system:invalidPipelines";
   private static final String SYSTEM_ERROR_PIPELINES = "system:errorPipelines";
   private static final String SHARED_WITH_ME_PIPELINES = "system:sharedWithMePipelines";
   private static final String SAMPLE_MICROSERVICE_PIPELINE = "sampleMicroservicePipeline.json";
   private static final String PIPELINE_IDS = "pipelineIds";
   private static final List SYSTEM_PIPELINE_LABELS = ImmutableList.of("system:allPipelines", "system:samplePipelines", "system:edgePipelines", "system:microServicePipelines", "system:runningPipelines", "system:nonRunningPipelines", "system:invalidPipelines", "system:errorPipelines", "system:sharedWithMePipelines");
   private static final List DPM_ENABLED_SYSTEM_PIPELINE_LABELS = ImmutableList.of("system:allPipelines", "system:samplePipelines", "system:publishedPipelines", "system:dpmControlledPipelines", "system:localPipelines", "system:edgePipelines", "system:microServicePipelines", "system:runningPipelines", "system:nonRunningPipelines", "system:invalidPipelines", "system:errorPipelines", "system:sharedWithMePipelines", new String[0]);
   private static final Logger LOG = LoggerFactory.getLogger(PipelineStoreResource.class);
   private static final String CONNECTIONS_METADATA_JSON_FILE = "connections_metadata.json";
   private final RuntimeInfo runtimeInfo;
   private final BuildInfo buildInfo;
   private final Configuration configuration;
   private final Manager manager;
   private final PipelineStoreTask store;
   private final StageLibraryTask stageLibrary;
   private final CredentialStoresTask credentialStoresTask;
   private final URI uri;
   private final String user;
   private final Activation activation;

   @Inject
   public PipelineStoreResource(URI uri, Principal principal, StageLibraryTask stageLibrary, CredentialStoresTask credentialStoresTask, PipelineStoreTask store, RuntimeInfo runtimeInfo, BuildInfo buildInfo, Configuration configuration, Manager manager, UserGroupManager userGroupManager, AclStoreTask aclStore, Activation activation) {
      this.uri = uri;
      this.user = principal.getName();
      this.stageLibrary = stageLibrary;
      this.credentialStoresTask = credentialStoresTask;
      this.runtimeInfo = runtimeInfo;
      this.buildInfo = buildInfo;
      this.configuration = configuration;
      this.manager = manager;
      this.activation = activation;
      PipelineBeanCreator.prepareForConnections(configuration, runtimeInfo);
      UserJson currentUser;
      if (runtimeInfo.isDPMEnabled()) {
         currentUser = new UserJson((SSOPrincipal)principal);
      } else {
         currentUser = userGroupManager.getUser(principal);
      }

      if (runtimeInfo.isAclEnabled()) {
         this.store = new AclPipelineStoreTask(store, aclStore, currentUser);
      } else {
         this.store = store;
      }

   }

   @Path("/pipelines/count")
   @GET
   @ApiOperation(
      value = "Returns total Pipelines count",
      response = Map.class,
      responseContainer = "List",
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   public Response getPipelinesCount() throws PipelineStoreException {
      return Response.ok().type("application/json").entity(ImmutableMap.of("count", this.store.getPipelines().size())).build();
   }

   @Path("/pipelines/systemLabels")
   @GET
   @ApiOperation(
      value = "Returns System Pipeline Labels",
      response = List.class,
      responseContainer = "List",
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   public Response getSystemPipelineLabels() {
      return Response.ok().type("application/json").entity(this.runtimeInfo.isDPMEnabled() ? DPM_ENABLED_SYSTEM_PIPELINE_LABELS : SYSTEM_PIPELINE_LABELS).build();
   }

   @Path("/pipelines/labels")
   @GET
   @ApiOperation(
      value = "Returns all Pipeline labels",
      response = List.class,
      responseContainer = "List",
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   public Response getPipelineLabels() throws PipelineStoreException {
      List pipelineInfoList = this.store.getPipelines();
      Set pipelineLabels = new HashSet();
      Iterator var3 = pipelineInfoList.iterator();

      while(var3.hasNext()) {
         PipelineInfo pipelineInfo = (PipelineInfo)var3.next();
         Map metadata = pipelineInfo.getMetadata();
         if (metadata != null && metadata.containsKey("labels")) {
            List labels = (List)metadata.get("labels");
            pipelineLabels.addAll(labels);
         }
      }

      return Response.ok().type("application/json").entity(pipelineLabels).build();
   }

   @Path("/pipelines")
   @GET
   @ApiOperation(
      value = "Returns all Pipeline Configuration Info",
      response = PipelineInfoJson.class,
      responseContainer = "List",
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   public Response getPipelines(@QueryParam("filterText") @DefaultValue("") String filterText, @QueryParam("label") String label, @QueryParam("offset") @DefaultValue("0") int offset, @QueryParam("len") @DefaultValue("-1") int len, @QueryParam("orderBy") @DefaultValue("NAME") PipelineOrderByFields orderBy, @QueryParam("order") @DefaultValue("ASC") Order order, @QueryParam("includeStatus") @DefaultValue("false") boolean includeStatus) throws PipelineException {
      RestAPIUtils.injectPipelineInMDC("*");
      List<PipelineInfo> pipelineInfoList;
      if ("system:samplePipelines".equals(label)) {
         pipelineInfoList = this.store.getSamplePipelines();
      } else {
         pipelineInfoList = (List)this.store.getPipelines().stream().filter((p) -> {
            boolean includeInList = true;

            try {
               this.manager.getPipelineState(p.getPipelineId(), p.getLastRev());
            } catch (Exception var4) {
               LOG.error(Utils.format("State file not found for pipeline {}", new Object[]{p.getTitle()}), var4);
               includeInList = false;
            }

            return includeInList;
         }).collect(Collectors.toList());
      }

      Map pipelineStateCache = new HashMap();
      Collection filteredCollection = Collections2.filter(pipelineInfoList, (pipelineInfo) -> {
         String title = pipelineInfo.getTitle() != null ? pipelineInfo.getTitle() : pipelineInfo.getPipelineId();
         if (filterText != null && !title.toLowerCase().contains(filterText.toLowerCase())) {
            return false;
         } else {
            if (label != null) {
               try {
                  Map metadata = pipelineInfo.getMetadata();
                  PipelineState state;
                  switch (label) {
                     case "system:allPipelines":
                     case "system:samplePipelines":
                        return true;
                     case "system:edgePipelines":
                        state = this.manager.getPipelineState(pipelineInfo.getPipelineId(), pipelineInfo.getLastRev());
                        pipelineStateCache.put(pipelineInfo.getPipelineId(), state);
                        return state.getExecutionMode().equals(ExecutionMode.EDGE);
                     case "system:microServicePipelines":
                        return metadata != null && metadata.containsKey("MICROSERVICE");
                     case "system:runningPipelines":
                        state = this.manager.getPipelineState(pipelineInfo.getPipelineId(), pipelineInfo.getLastRev());
                        pipelineStateCache.put(pipelineInfo.getPipelineId(), state);
                        return state.getStatus().isActive();
                     case "system:nonRunningPipelines":
                        state = this.manager.getPipelineState(pipelineInfo.getPipelineId(), pipelineInfo.getLastRev());
                        pipelineStateCache.put(pipelineInfo.getPipelineId(), state);
                        return !state.getStatus().isActive();
                     case "system:invalidPipelines":
                        return !pipelineInfo.isValid();
                     case "system:errorPipelines":
                        state = this.manager.getPipelineState(pipelineInfo.getPipelineId(), pipelineInfo.getLastRev());
                        pipelineStateCache.put(pipelineInfo.getPipelineId(), state);
                        PipelineStatus status = state.getStatus();
                        return status == PipelineStatus.START_ERROR || status == PipelineStatus.RUNNING_ERROR || status == PipelineStatus.RUN_ERROR || status == PipelineStatus.CONNECT_ERROR;
                     case "system:publishedPipelines":
                        state = this.manager.getPipelineState(pipelineInfo.getPipelineId(), pipelineInfo.getLastRev());
                        pipelineStateCache.put(pipelineInfo.getPipelineId(), state);
                        return !this.isRemotePipeline(state) && metadata != null && metadata.containsKey("dpm.pipeline.id");
                     case "system:dpmControlledPipelines":
                        state = this.manager.getPipelineState(pipelineInfo.getPipelineId(), pipelineInfo.getLastRev());
                        pipelineStateCache.put(pipelineInfo.getPipelineId(), state);
                        return this.isRemotePipeline(state);
                     case "system:localPipelines":
                        return metadata == null || !metadata.containsKey("dpm.pipeline.id");
                     case "system:sharedWithMePipelines":
                        return !pipelineInfo.getCreator().equals(this.user);
                  }

                  if (metadata == null || !metadata.containsKey("labels")) {
                     return false;
                  }

                  List labels = (List)metadata.get("labels");
                  if (!labels.contains(label)) {
                     return false;
                  }
               } catch (PipelineException var12) {
                  var12.printStackTrace();
               }
            }

            return true;
         }
      });
      List<PipelineInfo> filteredList = new ArrayList(filteredCollection);
      filteredList.sort((p1, p2) -> {
         PipelineInfo p1State;
         if (order.equals(Order.DESC)) {
            p1State = p1;
            p1 = p2;
            p2 = p1State;
         }

         if (orderBy.equals(PipelineOrderByFields.NAME)) {
            return p1.getPipelineId().compareTo(p2.getPipelineId());
         } else if (orderBy.equals(PipelineOrderByFields.TITLE)) {
            String p1Title = p1.getTitle() != null ? p1.getTitle() : p1.getPipelineId();
            String p2Title = p2.getTitle() != null ? p2.getTitle() : p2.getPipelineId();
            return p1Title.compareTo(p2Title);
         } else if (orderBy.equals(PipelineOrderByFields.LAST_MODIFIED)) {
            return p2.getLastModified().compareTo(p1.getLastModified());
         } else if (orderBy.equals(PipelineOrderByFields.CREATED)) {
            return p2.getCreated().compareTo(p1.getCreated());
         } else if (orderBy.equals(PipelineOrderByFields.CREATOR)) {
            return p1.getCreator().compareTo(p2.getCreator());
         } else {
            if (orderBy.equals(PipelineOrderByFields.STATUS)) {
               try {
                  p1State = null;
                  PipelineState p2State = null;
                  PipelineState p1Statex;
                  if (pipelineStateCache.containsKey(p1.getPipelineId())) {
                     p1Statex = (PipelineState)pipelineStateCache.get(p1.getPipelineId());
                  } else {
                     p1Statex = this.manager.getPipelineState(p1.getPipelineId(), p1.getLastRev());
                     pipelineStateCache.put(p1.getPipelineId(), p1Statex);
                  }

                  if (pipelineStateCache.containsKey(p2.getPipelineId())) {
                     p2State = (PipelineState)pipelineStateCache.get(p2.getPipelineId());
                  } else {
                     p2State = this.manager.getPipelineState(p2.getPipelineId(), p2.getLastRev());
                     pipelineStateCache.put(p2.getPipelineId(), p2State);
                  }

                  if (p1Statex != null && p2State != null) {
                     return p1Statex.getStatus().compareTo(p2State.getStatus());
                  }
               } catch (PipelineException var8) {
                  LOG.debug("Failed to get Pipeline State - " + var8.getLocalizedMessage());
               }
            }

            return 0;
         }
      });
      Object responseData;
      if (filteredList.size() > 0) {
         int endIndex = offset + len;
         if (len == -1 || endIndex > filteredList.size()) {
            endIndex = filteredList.size();
         }

         List subList = BeanHelper.wrapPipelineInfo(filteredList.subList(offset, endIndex));
         if (includeStatus) {
            List statusList = new ArrayList(subList.size());
            if (!"system:samplePipelines".equals(label)) {
               Iterator var16 = subList.iterator();

               while(var16.hasNext()) {
                  PipelineInfoJson pipelineInfoJson = (PipelineInfoJson)var16.next();
                  PipelineState state = (PipelineState)pipelineStateCache.get(pipelineInfoJson.getPipelineId());
                  if (state == null) {
                     state = this.manager.getPipelineState(pipelineInfoJson.getPipelineId(), pipelineInfoJson.getLastRev());
                  }

                  if (state != null) {
                     statusList.add(BeanHelper.wrapPipelineState(state, true));
                  }
               }
            }

            responseData = ImmutableList.of(subList, statusList);
         } else {
            responseData = subList;
         }
      } else if (includeStatus) {
         responseData = ImmutableList.of(Collections.emptyList(), Collections.emptyList());
      } else {
         responseData = Collections.emptyList();
      }

      return Response.ok().type("application/json").entity(responseData).header("TOTAL_COUNT", filteredList.size()).build();
   }

   @Path("/pipelines/delete")
   @POST
   @ApiOperation(
      value = "Deletes Pipelines",
      response = PipelineInfoJson.class,
      responseContainer = "List",
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin"})
   public Response deletePipelines(List pipelineIds, @Context SecurityContext context) throws PipelineException {
      RestAPIUtils.injectPipelineInMDC("*");
      Iterator var3 = pipelineIds.iterator();

      while(var3.hasNext()) {
         String pipelineId = (String)var3.next();
         if (this.store.isRemotePipeline(pipelineId, "0") && !context.isUserInRole("admin") && !context.isUserInRole("datacollector:admin")) {
            throw new PipelineException(ContainerError.CONTAINER_01101, new Object[]{"DELETE_PIPELINE", pipelineId});
         }

         this.store.deleteRules(pipelineId);
         this.store.delete(pipelineId);
      }

      return Response.ok().build();
   }

   @Path("/pipelines/deleteByFiltering")
   @POST
   @ApiOperation(
      value = "Deletes filtered Pipelines",
      response = PipelineInfoJson.class,
      responseContainer = "List",
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin"})
   public Response deletePipelinesByFiltering(@QueryParam("filterText") @DefaultValue("") String filterText, @QueryParam("label") String label, @Context SecurityContext context) throws PipelineException {
      RestAPIUtils.injectPipelineInMDC("*");
      List pipelineInfoList = this.store.getPipelines();
      List deletepipelineIds = new ArrayList();
      Iterator var6 = pipelineInfoList.iterator();

      while(true) {
         PipelineInfo pipelineInfo;
         do {
            while(true) {
               do {
                  if (!var6.hasNext()) {
                     return Response.ok().entity(deletepipelineIds).build();
                  }

                  pipelineInfo = (PipelineInfo)var6.next();
               } while(filterText != null && !pipelineInfo.getPipelineId().toLowerCase().contains(filterText.toLowerCase()));

               if (label == null) {
                  break;
               }

               Map metadata = pipelineInfo.getMetadata();
               if (metadata != null && metadata.containsKey("labels")) {
                  List labels = (List)metadata.get("labels");
                  if (!labels.contains(label)) {
                     continue;
                  }
                  break;
               }
            }
         } while(this.store.isRemotePipeline(pipelineInfo.getPipelineId(), "0") && !context.isUserInRole("admin") && !context.isUserInRole("datacollector:admin"));

         this.store.deleteRules(pipelineInfo.getPipelineId());
         this.store.delete(pipelineInfo.getPipelineId());
         deletepipelineIds.add(pipelineInfo.getPipelineId());
      }
   }

   @Path("/pipelines/import")
   @POST
   @ApiOperation(
      value = "Import Pipelines from compressed archive",
      authorizations = {@Authorization("basic")}
   )
   @Consumes({"multipart/form-data"})
   @RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin"})
   public Response importPipelines(@FormDataParam("file") InputStream uploadedInputStream, @QueryParam("encryptCredentials") @DefaultValue("false") boolean encryptCredentials, @Context SecurityContext context) throws IOException {
      RestAPIUtils.injectPipelineInMDC("*");
      List successEntities = new ArrayList();
      List errorMessages = new ArrayList();
      ObjectMapper objectMapper = ObjectMapperFactory.get();
      ZipInputStream zipInputStream = new ZipInputStream(uploadedInputStream);

      ZipEntry entry;
      try {
         while((entry = zipInputStream.getNextEntry()) != null) {
            if (!entry.getName().startsWith("__MACOSX") && !entry.getName().startsWith(".") && entry.getName().endsWith(".json") && !entry.isDirectory() && !entry.getName().equals("connections_metadata.json")) {
               try {
                  String pipelineEnvelopeString = IOUtils.toString(zipInputStream);
                  PipelineEnvelopeJson envelope = (PipelineEnvelopeJson)objectMapper.readValue(pipelineEnvelopeString, PipelineEnvelopeJson.class);
                  this.importPipelineEnvelope(envelope.getPipelineConfig().getTitle(), "0", false, true, envelope, false, false, encryptCredentials, false);
                  successEntities.add(envelope.getPipelineConfig().getInfo());
               } catch (Exception var12) {
                  errorMessages.add(Utils.format("Failed to import from file: {}. Error: {} ", new Object[]{entry.getName(), var12.getMessage()}));
               }
            }
         }
      } catch (Throwable var13) {
         try {
            zipInputStream.close();
         } catch (Throwable var11) {
            var13.addSuppressed(var11);
         }

         throw var13;
      }

      zipInputStream.close();
      return Response.status(207).type("application/json").entity(new MultiStatusResponseJson(successEntities, errorMessages)).build();
   }

   @Path("/pipelines/export")
   @POST
   @ApiOperation(
      value = "Export Pipelines in single compressed archive",
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/octet-stream"})
   @PermitAll
   public Response exportPipelines(List pipelineIds, @QueryParam("includeLibraryDefinitions") @DefaultValue("false") boolean includeLibraryDefinitions, @QueryParam("includePlainTextCredentials") @DefaultValue("true") boolean includePlainTextCredentials, @QueryParam("includeStageIcons") @DefaultValue("true") boolean includeStageIcons, @Context SecurityContext context) {
      RestAPIUtils.injectPipelineInMDC("*");
      String fileName = "pipelines.zip";
      StreamingOutput streamingOutput = (output) -> {
         ZipOutputStream pipelineZip = new ZipOutputStream(new BufferedOutputStream(output));
         Iterator var7 = pipelineIds.iterator();

         while(var7.hasNext()) {
            String pipelineId = (String)var7.next();

            try {
               PipelineConfiguration pipelineConfig = this.store.load(pipelineId, "0");
               RuleDefinitions ruleDefinitions = this.store.retrieveRules(pipelineId, "0");
               PipelineEnvelopeJson pipelineEnvelope = PipelineConfigurationUtil.getPipelineEnvelope(this.stageLibrary, this.credentialStoresTask, this.configuration, pipelineConfig, ruleDefinitions, includeLibraryDefinitions, includePlainTextCredentials, includeStageIcons);
               pipelineZip.putNextEntry(new ZipEntry(pipelineConfig.getPipelineId() + ".json"));
               pipelineZip.write(ObjectMapperFactory.get().writeValueAsString(pipelineEnvelope).getBytes());
               pipelineZip.closeEntry();
            } catch (Exception var12) {
               LOG.error("Failed to export pipeline: {}", var12.getMessage());
            }
         }

         pipelineZip.close();
      };
      return Response.ok(streamingOutput).header("Content-Disposition", "attachment; filename=\"" + fileName + "\"").build();
   }

   @Path("/pipeline/{pipelineId}")
   @GET
   @ApiOperation(
      value = "Find Pipeline Configuration by name and revision",
      response = PipelineConfigurationJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   public Response getPipelineInfo(@PathParam("pipelineId") String name, @QueryParam("rev") @DefaultValue("0") String rev, @QueryParam("get") @DefaultValue("pipeline") String get, @QueryParam("attachment") @DefaultValue("false") Boolean attachment) throws PipelineException {
      if (!get.equals("samplePipeline")) {
         PipelineInfo pipelineInfo = this.store.getInfo(name);
         RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
      }

      String title = name;
      Object data;
      switch (get) {
         case "pipeline":
            PipelineConfiguration pipeline = this.store.load(name, rev);
            PipelineConfigurationValidator validator = (new PipelineConfigurationValidator.Builder()).setStageLibraryTask(this.stageLibrary).setBuildInfo(this.buildInfo).setName(name).setPipelineConfiguration(pipeline).setUser(this.user).setConnections(new HashMap()).build();
            pipeline = validator.validate();
            data = BeanHelper.wrapPipelineConfiguration(pipeline);
            title = pipeline.getTitle() != null ? pipeline.getTitle() : pipeline.getInfo().getPipelineId();
            break;
         case "info":
            data = BeanHelper.wrapPipelineInfo(this.store.getInfo(name));
            break;
         case "history":
            data = BeanHelper.wrapPipelineRevInfo(this.store.getHistory(name));
            break;
         case "samplePipeline":
            data = this.store.loadSamplePipeline(name);
            break;
         default:
            throw new IllegalArgumentException(Utils.format("Invalid value for parameter 'get': {}", new Object[]{get}));
      }

      if (attachment) {
         Map envelope = new HashMap();
         envelope.put("pipelineConfig", data);
         RuleDefinitions ruleDefinitions = this.store.retrieveRules(name, rev);
         envelope.put("pipelineRules", BeanHelper.wrapRuleDefinitions(ruleDefinitions));
         return Response.ok().header("Content-Disposition", "attachment; filename=\"" + title + ".json\"").type("application/json").entity(envelope).build();
      } else {
         return Response.ok().type("application/json").entity(data).build();
      }
   }

   @Path("/pipeline/{pipelineTitle}")
   @PUT
   @ApiOperation(
      value = "Add a new Pipeline Configuration to the store",
      response = PipelineConfigurationJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin", "dpm-system"})
   public Response createPipeline(@PathParam("pipelineTitle") String pipelineTitle, @QueryParam("description") @DefaultValue("") String description, @QueryParam("autoGeneratePipelineId") @DefaultValue("false") boolean autoGeneratePipelineId, @QueryParam("draft") @DefaultValue("false") boolean draft, @QueryParam("pipelineType") @DefaultValue("DATA_COLLECTOR") String pipelineType, @QueryParam("pipelineLabel") @DefaultValue("") String pipelineLabel) throws PipelineException, IOException {
      String pipelineId = pipelineTitle;
      if (autoGeneratePipelineId) {
         pipelineId = PipelineConfigurationUtil.generatePipelineId(pipelineTitle);
      }

      RestAPIUtils.injectPipelineInMDC(PIIMasker.maskIfNeededByDefaultValue(pipelineTitle) + "/" + PIIMasker.maskIfNeededByHash(pipelineId));
      PipelineConfiguration pipelineConfig = this.store.create(this.user, pipelineId, pipelineTitle, description, false, draft, new HashMap());
      List newConfigs;
      if (pipelineType.equals("DATA_COLLECTOR_EDGE")) {
         newConfigs = this.createWithNewConfig(pipelineConfig.getConfiguration(), ImmutableMap.of("executionMode", new Config("executionMode", ExecutionMode.EDGE.name())));
         pipelineConfig.setConfiguration(newConfigs);
         if (!draft) {
            pipelineConfig = this.store.save(this.user, pipelineConfig.getPipelineId(), pipelineConfig.getInfo().getLastRev(), pipelineConfig.getDescription(), pipelineConfig, true);
         }
      } else if (pipelineType.equals("STREAMING")) {
         this.setStreamingModeDefaults(pipelineConfig);
         if (!draft) {
            pipelineConfig = this.store.save(this.user, pipelineConfig.getPipelineId(), pipelineConfig.getInfo().getLastRev(), pipelineConfig.getDescription(), pipelineConfig, true);
         }
      } else if (pipelineType.equals("MICROSERVICE")) {
         ClassLoader classLoader = PipelineStoreResource.class.getClassLoader();
         InputStream inputStream = classLoader.getResourceAsStream("sampleMicroservicePipeline.json");

         try {
            PipelineEnvelopeJson microServiceTemplateJson = (PipelineEnvelopeJson)ObjectMapperFactory.get().readValue(inputStream, PipelineEnvelopeJson.class);
            PipelineConfiguration microServiceTemplate = BeanHelper.unwrapPipelineConfiguration(microServiceTemplateJson.getPipelineConfig());
            microServiceTemplate.setUuid(pipelineConfig.getUuid());
            microServiceTemplate.setTitle(pipelineConfig.getTitle());
            microServiceTemplate.setPipelineId(pipelineConfig.getPipelineId());
            if (microServiceTemplate.getMetadata() == null) {
               microServiceTemplate.setMetadata(new HashMap());
            }

            microServiceTemplate.getMetadata().put("MICROSERVICE", true);
            if (!draft) {
               pipelineConfig = this.store.save(this.user, pipelineConfig.getPipelineId(), pipelineConfig.getInfo().getLastRev(), microServiceTemplate.getDescription(), microServiceTemplate, false);
            } else {
               microServiceTemplate.setInfo(pipelineConfig.getInfo());
               pipelineConfig = microServiceTemplate;
            }
         } catch (Throwable var14) {
            if (inputStream != null) {
               try {
                  inputStream.close();
               } catch (Throwable var13) {
                  var14.addSuppressed(var13);
               }
            }

            throw var14;
         }

         if (inputStream != null) {
            inputStream.close();
         }
      }

      if (this.runtimeInfo != null && this.runtimeInfo.isDPMEnabled() && "streamflake".equalsIgnoreCase(this.runtimeInfo.getComponentType()) && this.configuration.get("pipeline.config.snowflake.connection", Boolean.FALSE)) {
         newConfigs = this.createWithNewConfig(pipelineConfig.getConfiguration(), ImmutableMap.of("useSnowflakeConnection", new Config("useSnowflakeConnection", "true")));
         pipelineConfig.setConfiguration(newConfigs);
         if (!draft) {
            pipelineConfig = this.store.save(this.user, pipelineConfig.getPipelineId(), pipelineConfig.getInfo().getLastRev(), pipelineConfig.getDescription(), pipelineConfig, true);
         }
      }

      RuleDefinitions ruleDefinitions = new RuleDefinitions(3, 3, createMetricsRuleDefinitions(System.currentTimeMillis()), Collections.emptyList(), Collections.emptyList(), Collections.emptyList(), null, this.stageLibrary.getPipelineRules().getPipelineRulesDefaultConfigs());
      this.store.storeRules(pipelineId, "0", ruleDefinitions, draft);
      if (!pipelineLabel.isEmpty()) {
         Map metadata = pipelineConfig.getMetadata();
         metadata = metadata == null ? new HashMap() : metadata;
         Object objLabels = ((Map)metadata).get("labels");
         List metaLabels = objLabels == null ? new ArrayList() : (List)objLabels;
         ((List)metaLabels).add(pipelineLabel);
         ((Map)metadata).put("labels", metaLabels);
         this.store.saveMetadata(this.user, pipelineId, "0", (Map)metadata);
      }

      PipelineConfigurationValidator validator = (new PipelineConfigurationValidator.Builder()).setStageLibraryTask(this.stageLibrary).setBuildInfo(this.buildInfo).setName(pipelineId).setPipelineConfiguration(pipelineConfig).setUser(this.user).setConnections(new HashMap()).build();
      pipelineConfig = validator.validate();
      return draft ? Response.created(UriBuilder.fromUri(this.uri).path(pipelineId).build(new Object[0])).entity(PipelineConfigurationUtil.getPipelineEnvelope(this.stageLibrary, this.credentialStoresTask, this.configuration, pipelineConfig, ruleDefinitions, false, true, false)).build() : Response.created(UriBuilder.fromUri(this.uri).path(pipelineId).build(new Object[0])).entity(BeanHelper.wrapPipelineConfiguration(pipelineConfig)).build();
   }

   public static @NotNull List createMetricsRuleDefinitions(long timestamp) {
      List metricsRuleDefinitions = new ArrayList();
      metricsRuleDefinitions.add(new MetricsRuleDefinition("badRecordsAlertID", "High incidence of Error Records", "pipeline.batchErrorRecords.counter", MetricType.COUNTER, MetricElement.COUNTER_COUNT, "${value() > 100}", false, false, timestamp));
      metricsRuleDefinitions.add(new MetricsRuleDefinition("stageErrorAlertID", "High incidence of Stage Errors", "pipeline.batchErrorMessages.counter", MetricType.COUNTER, MetricElement.COUNTER_COUNT, "${value() > 100}", false, false, timestamp));
      metricsRuleDefinitions.add(new MetricsRuleDefinition("idleGaugeID", "Pipeline is Idle", "RuntimeStatsGauge.gauge", MetricType.GAUGE, MetricElement.TIME_OF_LAST_RECEIVED_RECORD, "${time:now() - value() > 120000}", false, false, timestamp));
      metricsRuleDefinitions.add(new MetricsRuleDefinition("batchTimeAlertID", "Batch taking more time to process", "RuntimeStatsGauge.gauge", MetricType.GAUGE, MetricElement.CURRENT_BATCH_AGE, "${value() > 200}", false, false, timestamp));
      return metricsRuleDefinitions;
   }
//
//   @Path("/fragment/{pipelineFragmentTitle}")
//   @PUT
//   @Consumes({"application/json"})
//   @Produces({"application/json"})
//   @RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin", "dpm-system"})
//   public Response createPipelineFragment(@PathParam("pipelineFragmentTitle") String pipelineFragmentTitle, @QueryParam("description") @DefaultValue("") String description, @QueryParam("draft") @DefaultValue("true") boolean draft, @QueryParam("executionMode") ExecutionMode executionMode, List stageConfigurations) throws PipelineException {
//      String pipelineId = PipelineConfigurationUtil.generatePipelineId(pipelineFragmentTitle);
//      RestAPIUtils.injectPipelineInMDC(PIIMasker.maskIfNeededByDefaultValue(pipelineFragmentTitle) + "/" + PIIMasker.maskIfNeededByHash(pipelineId));
//      PipelineFragmentConfiguration pipelineFragmentConfig = this.store.createPipelineFragment(this.user, pipelineId, pipelineFragmentTitle, description, draft);
//      List<StageConfiguration> stageInstances;
//      if (executionMode != null) {
//         stageInstances = this.createWithNewConfig(pipelineFragmentConfig.getConfiguration(), ImmutableMap.of("executionMode", new Config("executionMode", executionMode.name())));
//         pipelineFragmentConfig.setConfiguration(stageInstances);
//      }
//
//      if (!CollectionUtils.isEmpty(stageConfigurations)) {
//         stageInstances = BeanHelper.unwrapStageConfigurations(stageConfigurations);
//         List availableOutputLanes = (List)stageInstances.stream().map(StageConfiguration::getOutputAndEventLanes).collect(ArrayList::new, List::addAll, List::addAll);
//         stageInstances.forEach((stageConfiguration) -> {
//            Stream var10000 = stageConfiguration.getInputLanes().stream();
//            Objects.requireNonNull(availableOutputLanes);
//            List filteredInputLanes = (List)var10000.filter(availableOutputLanes::contains).collect(Collectors.toList());
//            stageConfiguration.getInputLanes().clear();
//            stageConfiguration.getInputLanes().addAll(filteredInputLanes);
//         });
//         pipelineFragmentConfig.setStages(stageInstances);
//      }
//
//      RuleDefinitions ruleDefinitions = new RuleDefinitions(3, 3, Collections.emptyList(), Collections.emptyList(), Collections.emptyList(), Collections.emptyList(), null, this.stageLibrary.getPipelineRules().getPipelineRulesDefaultConfigs());
//      this.store.storeRules(pipelineId, "0", ruleDefinitions, draft);
//      PipelineFragmentConfigurationValidator validator = (new PipelineFragmentConfigurationValidator.Builder()).setStageLibraryTask(this.stageLibrary).setBuildInfo(this.buildInfo).setName(pipelineId).setPipelineFragmentConfiguration(pipelineFragmentConfig).setUser(this.user).setConnections(new HashMap()).build();
//      pipelineFragmentConfig = validator.validate();
//      return draft ? Response.created(UriBuilder.fromUri(this.uri).path(pipelineId).build(new Object[0])).entity(PipelineConfigurationUtil.getPipelineFragmentEnvelope(this.stageLibrary, pipelineFragmentConfig, ruleDefinitions, false, false)).build() : Response.created(UriBuilder.fromUri(this.uri).path(pipelineId).build(new Object[0])).entity(BeanHelper.wrapPipelineFragmentConfiguration(pipelineFragmentConfig)).build();
//   }

   @Path("/pipeline/{pipelineId}")
   @DELETE
   @ApiOperation(
      value = "Delete Pipeline Configuration by name",
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin", "dpm-system"})
   public Response deletePipeline(@PathParam("pipelineId") String name, @Context SecurityContext context) throws PipelineException {
      PipelineInfo pipelineInfo = this.store.getInfo(name);
      RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
      if (this.store.isRemotePipeline(name, "0") && !context.isUserInRole("admin") && !context.isUserInRole("datacollector:admin")) {
         throw new PipelineException(ContainerError.CONTAINER_01101, new Object[]{"DELETE_PIPELINE", name});
      } else {
         this.store.deleteRules(name);
         this.store.delete(name);
         return Response.ok().build();
      }
   }

   @Path("/pipeline/{pipelineId}")
   @POST
   @ApiOperation(
      value = "Update an existing Pipeline Configuration by name",
      response = PipelineConfigurationJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Consumes({"application/json"})
   @Produces({"application/json"})
   @RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin", "dpm-system"})
   public Response savePipeline(@PathParam("pipelineId") String name, @QueryParam("rev") @DefaultValue("0") String rev, @QueryParam("description") String description, @QueryParam("encryptCredentials") @DefaultValue("false") boolean encryptCredentials, @ApiParam(name = "pipeline",required = true) PipelineConfigurationJson pipeline) throws PipelineException {
      if (this.store.isRemotePipeline(name, rev)) {
         throw new PipelineException(ContainerError.CONTAINER_01101, new Object[]{"SAVE_PIPELINE", name});
      } else {
         PipelineInfo pipelineInfo = this.store.getInfo(name);
         RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
         PipelineConfiguration pipelineConfig = BeanHelper.unwrapPipelineConfiguration(pipeline);
         PipelineConfigurationValidator validator = (new PipelineConfigurationValidator.Builder()).setStageLibraryTask(this.stageLibrary).setBuildInfo(this.buildInfo).setName(name).setPipelineConfiguration(pipelineConfig).setRuntimeInfo(this.runtimeInfo).setUser(this.user).setConnections(new HashMap()).build();
         pipelineConfig = validator.validate();
         pipelineConfig = this.store.save(this.user, name, rev, description, pipelineConfig, encryptCredentials);
         return Response.ok().entity(BeanHelper.wrapPipelineConfiguration(pipelineConfig)).build();
      }
   }

   @Path("/pipeline/{pipelineId}/uiInfo")
   @POST
   @ApiOperation(
      value = "",
      hidden = true
   )
   @Consumes({"application/json"})
   @Produces({"application/json"})
   @RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin", "dpm-system"})
   public Response saveUiInfo(@PathParam("pipelineId") String name, @QueryParam("rev") @DefaultValue("0") String rev, Map uiInfo) throws PipelineException {
      PipelineInfo pipelineInfo = this.store.getInfo(name);
      RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
      this.store.saveUiInfo(name, rev, uiInfo);
      return Response.ok().build();
   }

   @Path("/pipeline/{pipelineId}/metadata")
   @POST
   @ApiOperation(
      value = "",
      hidden = true
   )
   @Consumes({"application/json"})
   @Produces({"application/json"})
   @RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin", "dpm-system"})
   public Response saveMetadata(@PathParam("pipelineId") String name, @QueryParam("rev") @DefaultValue("0") String rev, Map metadata) throws PipelineException {
      PipelineInfo pipelineInfo = this.store.getInfo(name);
      RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
      this.store.saveMetadata(this.user, name, rev, metadata);
      return Response.ok().build();
   }

   @Path("/pipeline/{pipelineId}/rules")
   @GET
   @ApiOperation(
      value = "Find Pipeline Rules by name and revision",
      response = RuleDefinitionsJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   public Response getPipelineRules(@PathParam("pipelineId") String pipelineId, @QueryParam("rev") @DefaultValue("0") String rev) throws PipelineException {
      PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
      RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
      RuleDefinitions ruleDefinitions = this.store.retrieveRules(pipelineId, rev);
      if (ruleDefinitions != null) {
         PipelineConfiguration pipelineConfiguration = this.store.load(pipelineId, rev);
         PipelineConfigBean pipelineConfigBean = PipelineBeanCreator.get().create(pipelineConfiguration, new ArrayList(), null, null, null);
         RuleDefinitionValidator ruleDefinitionValidator = new RuleDefinitionValidator(pipelineId, ruleDefinitions, pipelineConfigBean != null ? pipelineConfigBean.constants : null);
         ruleDefinitionValidator.validateRuleDefinition();
      }

      return Response.ok().type("application/json").entity(BeanHelper.wrapRuleDefinitions(ruleDefinitions)).build();
   }

   @Path("/pipeline/{pipelineId}/rules")
   @POST
   @ApiOperation(
      value = "Update an existing Pipeline Rules by name",
      response = RuleDefinitionsJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"creator", "manager", "admin", "datacollector:creator", "datacollector:manager", "datacollector:admin", "dpm-system"})
   public Response savePipelineRules(@PathParam("pipelineId") String pipelineId, @QueryParam("rev") @DefaultValue("0") String rev, @ApiParam(name = "pipeline",required = true) RuleDefinitionsJson ruleDefinitionsJson) throws PipelineException {
      if (this.store.isRemotePipeline(pipelineId, rev)) {
         throw new PipelineException(ContainerError.CONTAINER_01101, new Object[]{"SAVE_RULES_PIPELINE", pipelineId});
      } else {
         PipelineInfo pipelineInfo = this.store.getInfo(pipelineId);
         RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
         RuleDefinitions ruleDefs = BeanHelper.unwrapRuleDefinitions(ruleDefinitionsJson);
         PipelineConfiguration pipelineConfiguration = this.store.load(pipelineId, rev);
         PipelineConfigBean pipelineConfigBean = PipelineBeanCreator.get().create(pipelineConfiguration, new ArrayList(), null, null, null);
         RuleDefinitionValidator ruleDefinitionValidator = new RuleDefinitionValidator(pipelineId, ruleDefs, pipelineConfigBean != null ? pipelineConfigBean.constants : null);
         ruleDefinitionValidator.validateRuleDefinition();
         ruleDefs = this.store.storeRules(pipelineId, rev, ruleDefs, false);
         return Response.ok().type("application/json").entity(BeanHelper.wrapRuleDefinitions(ruleDefs)).build();
      }
   }

   @Path("/pipeline/{pipelineId}/export")
   @GET
   @ApiOperation(
      value = "Export Pipeline Configuration & Rules by name and revision",
      response = PipelineEnvelopeJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   public Response exportPipeline(@PathParam("pipelineId") String name, @QueryParam("rev") @DefaultValue("0") String rev, @QueryParam("attachment") @DefaultValue("false") Boolean attachment, @QueryParam("includeLibraryDefinitions") @DefaultValue("false") boolean includeLibraryDefinitions, @QueryParam("includePlainTextCredentials") @DefaultValue("true") boolean includePlainTextCredentials, @QueryParam("includeStageIcons") @DefaultValue("true") boolean includeStageIcons) throws PipelineException {
      PipelineInfo pipelineInfo = this.store.getInfo(name);
      RestAPIUtils.injectPipelineInMDC(pipelineInfo.getTitle(), pipelineInfo.getPipelineId());
      PipelineConfiguration pipelineConfig = this.store.load(name, rev);
      PipelineConfigurationValidator validator = (new PipelineConfigurationValidator.Builder()).setStageLibraryTask(this.stageLibrary).setBuildInfo(this.buildInfo).setName(name).setPipelineConfiguration(pipelineConfig).setUser(this.user).setConnections(new HashMap()).build();
      pipelineConfig = validator.validate();
      RuleDefinitions ruleDefinitions = this.store.retrieveRules(name, rev);
      PipelineEnvelopeJson pipelineEnvelope = PipelineConfigurationUtil.getPipelineEnvelope(this.stageLibrary, this.credentialStoresTask, this.configuration, pipelineConfig, ruleDefinitions, includeLibraryDefinitions, includePlainTextCredentials, includeStageIcons);
      if (attachment) {
         String fileName = pipelineConfig.getTitle() != null ? pipelineConfig.getTitle() : pipelineConfig.getInfo().getPipelineId();
         return Response.ok().header("Content-Disposition", "attachment; filename=\"" + fileName + ".json\"").type("application/json").entity(pipelineEnvelope).build();
      } else {
         return Response.ok().type("application/json").entity(pipelineEnvelope).build();
      }
   }

   @Path("/pipeline/{pipelineId}/import")
   @POST
   @ApiOperation(
      value = "Import Pipeline Configuration & Rules",
      response = PipelineEnvelopeJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin", "dpm-system"})
   public Response importPipeline(@PathParam("pipelineId") String name, @QueryParam("rev") @DefaultValue("0") String rev, @QueryParam("overwrite") @DefaultValue("false") boolean overwrite, @QueryParam("autoGeneratePipelineId") @DefaultValue("false") boolean autoGeneratePipelineId, @QueryParam("draft") @DefaultValue("false") boolean draft, @QueryParam("includeLibraryDefinitions") @DefaultValue("true") boolean includeLibraryDefinitions, @QueryParam("encryptCredentials") @DefaultValue("false") boolean encryptCredentials, @QueryParam("includeStageIcons") @DefaultValue("true") boolean includeStageIcons, @ApiParam(name = "pipelineEnvelope",required = true) PipelineEnvelopeJson pipelineEnvelope) throws PipelineException {
      RestAPIUtils.injectPipelineInMDC("*");
      pipelineEnvelope = this.importPipelineEnvelope(name, rev, overwrite, autoGeneratePipelineId, pipelineEnvelope, draft, includeLibraryDefinitions, encryptCredentials, includeStageIcons);
      return Response.ok().type("application/json").entity(pipelineEnvelope).build();
   }

   @Path("/pipeline/{pipelineId}/importFromURL")
   @POST
   @ApiOperation(
      value = "Import Pipeline Configuration & Rules from HTTP URL",
      response = PipelineEnvelopeJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin", "dpm-system"})
   public Response importPipelineFromURL(@PathParam("pipelineId") String name, @QueryParam("rev") @DefaultValue("0") String rev, @QueryParam("pipelineHttpUrl") String pipelineHttpUrl, @QueryParam("overwrite") @DefaultValue("false") boolean overwrite, @QueryParam("autoGeneratePipelineId") @DefaultValue("false") boolean autoGeneratePipelineId, @QueryParam("draft") @DefaultValue("false") boolean draft, @QueryParam("includeLibraryDefinitions") @DefaultValue("true") boolean includeLibraryDefinitions, @QueryParam("encryptCredentials") @DefaultValue("false") boolean encryptCredentials, @QueryParam("includeStageIcons") @DefaultValue("true") boolean includeStageIcons) throws PipelineException, IOException {
      RestAPIUtils.injectPipelineInMDC("*");
      PipelineEnvelopeJson pipelineEnvelope = this.getPipelineEnvelopeFromFromUrl(pipelineHttpUrl);
      pipelineEnvelope = this.importPipelineEnvelope(name, rev, overwrite, autoGeneratePipelineId, pipelineEnvelope, draft, includeLibraryDefinitions, encryptCredentials, includeStageIcons);
      return Response.ok().type("application/json").entity(pipelineEnvelope).build();
   }

   private PipelineEnvelopeJson getPipelineEnvelopeFromFromUrl(String pipelineHttpUrl) throws IOException {
      PipelineEnvelopeJson pipelineEnvelope = null;
      Response response = ClientBuilder.newClient().target(pipelineHttpUrl).request().get();

      try {
         if (response.getStatus() != Status.OK.getStatusCode()) {
            throw new RuntimeException(Utils.format("Failed to fetch pipeline from URL '{}' status code '{}': {}", new Object[]{pipelineHttpUrl, response.getStatus(), response.readEntity(String.class)}));
         }

         String responseString = (String)response.readEntity(String.class);
         if (responseString != null && responseString.contains("\"pipelineConfig\"") && responseString.contains("\"pipelineRules\"")) {
            pipelineEnvelope = (PipelineEnvelopeJson)ObjectMapperFactory.get().readValue(responseString, PipelineEnvelopeJson.class);
         } else {
            pipelineEnvelope = new PipelineEnvelopeJson();
            PipelineConfigurationJson pipelineConfigurationJson = (PipelineConfigurationJson)ObjectMapperFactory.get().readValue(responseString, PipelineConfigurationJson.class);
            pipelineEnvelope.setPipelineConfig(pipelineConfigurationJson);
            RuleDefinitions ruleDefinitions = new RuleDefinitions(3, 3, Collections.emptyList(), Collections.emptyList(), Collections.emptyList(), Collections.emptyList(), null, this.stageLibrary.getPipelineRules().getPipelineRulesDefaultConfigs());
            pipelineEnvelope.setPipelineRules(BeanHelper.wrapRuleDefinitions(ruleDefinitions));
         }
      } catch (Throwable var8) {
         if (response != null) {
            try {
               response.close();
            } catch (Throwable var7) {
               var8.addSuppressed(var7);
            }
         }

         throw var8;
      }

      if (response != null) {
         response.close();
      }

      return pipelineEnvelope;
   }

   private PipelineEnvelopeJson importPipelineEnvelope(String name, String rev, boolean overwrite, boolean autoGeneratePipelineId, PipelineEnvelopeJson pipelineEnvelope, boolean draft, boolean includeLibraryDefinitions, boolean encryptCredentials, boolean includeStageIcons) throws PipelineException {
      PipelineConfigurationJson pipelineConfigurationJson = pipelineEnvelope.getPipelineConfig();
      PipelineConfiguration pipelineConfig = BeanHelper.unwrapPipelineConfiguration(pipelineConfigurationJson);
      PipelineConfigurationValidator validator = (new PipelineConfigurationValidator.Builder()).setStageLibraryTask(this.stageLibrary).setBuildInfo(this.buildInfo).setName(name).setPipelineConfiguration(pipelineConfig).setRuntimeInfo(this.runtimeInfo).setUser(this.user).setConnections(new HashMap()).build();
      pipelineConfig = validator.validate();
      RuleDefinitionsJson ruleDefinitionsJson = pipelineEnvelope.getPipelineRules();
      RuleDefinitions ruleDefinitions = BeanHelper.unwrapRuleDefinitions(ruleDefinitionsJson);
      String label = pipelineConfig.getTitle();
      if (Strings.isNullOrEmpty(label)) {
         label = name;
      }

      PipelineConfiguration newPipelineConfig;
      if (overwrite) {
         if (!draft && this.store.hasPipeline(name)) {
            newPipelineConfig = this.store.load(name, rev);
         } else {
            if (autoGeneratePipelineId) {
               name = PipelineConfigurationUtil.generatePipelineId(label);
            }

            newPipelineConfig = this.store.create(this.user, name, label, pipelineConfig.getDescription(), false, draft, new HashMap());
         }
      } else {
         if (autoGeneratePipelineId) {
            name = PipelineConfigurationUtil.generatePipelineId(label);
         }

         newPipelineConfig = this.store.create(this.user, name, label, pipelineConfig.getDescription(), false, draft, new HashMap());
      }

      if (!draft) {
         RuleDefinitions newRuleDefinitions = this.store.retrieveRules(name, rev);
         ruleDefinitions.setUuid(newRuleDefinitions.getUuid());
         pipelineConfig.setTitle(label);
         pipelineConfig.setUuid(newPipelineConfig.getUuid());
         pipelineConfig.setPipelineId(newPipelineConfig.getPipelineId());
         pipelineConfig = this.store.save(this.user, name, rev, pipelineConfig.getDescription(), pipelineConfig, encryptCredentials);
      }

      PipelineConfigBean pipelineConfigBean = PipelineBeanCreator.get().create(pipelineConfig, new ArrayList(), null, null, null);
      RuleDefinitionValidator ruleDefinitionValidator = new RuleDefinitionValidator(name, ruleDefinitions, pipelineConfigBean != null ? pipelineConfigBean.constants : null);
      ruleDefinitionValidator.validateRuleDefinition();
      if (!draft) {
         ruleDefinitions = this.store.storeRules(name, rev, ruleDefinitions, false);
      }

      return PipelineConfigurationUtil.getPipelineEnvelope(this.stageLibrary, this.credentialStoresTask, this.configuration, pipelineConfig, ruleDefinitions, includeLibraryDefinitions, true, includeStageIcons);
   }

//   @Path("/fragment/{fragmentId}/import")
//   @POST
//   @Produces({"application/json"})
//   @RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin", "dpm-system"})
//   public Response importPipelineFragment(@PathParam("fragmentId") String fragmentId, @QueryParam("draft") @DefaultValue("true") boolean draft, @QueryParam("includeLibraryDefinitions") @DefaultValue("true") boolean includeLibraryDefinitions, @QueryParam("includeStageIcons") @DefaultValue("true") boolean includeStageIcons, PipelineFragmentEnvelopeJson fragmentEnvelope) {
//      RestAPIUtils.injectPipelineInMDC("*");
//      fragmentEnvelope = this.importPipelineFragmentEnvelope(fragmentId, fragmentEnvelope, draft, includeLibraryDefinitions, includeStageIcons);
//      return Response.ok().type("application/json").entity(fragmentEnvelope).build();
//   }

   private PipelineFragmentEnvelopeJson importPipelineFragmentEnvelope(String fragmentId, PipelineFragmentEnvelopeJson fragmentEnvelope, boolean draft, boolean includeLibraryDefinitions, boolean includeStageIcons) {
      PipelineFragmentConfigurationJson fragmentConfigurationJson = fragmentEnvelope.getPipelineFragmentConfig();
      PipelineFragmentConfiguration fragmentConfig = BeanHelper.unwrapPipelineFragmentConfiguration(fragmentConfigurationJson);
      PipelineFragmentConfigurationValidator validator = (new PipelineFragmentConfigurationValidator.Builder()).setStageLibraryTask(this.stageLibrary).setBuildInfo(this.buildInfo).setName(fragmentId).setPipelineFragmentConfiguration(fragmentConfig).setUser(this.user).setConnections(new HashMap()).build();
      fragmentConfig = validator.validate();
      RuleDefinitionsJson ruleDefinitionsJson = fragmentEnvelope.getPipelineRules();
      RuleDefinitions ruleDefinitions = BeanHelper.unwrapRuleDefinitions(ruleDefinitionsJson);
      RuleDefinitionValidator ruleDefinitionValidator = new RuleDefinitionValidator(fragmentId, ruleDefinitions, null);
      ruleDefinitionValidator.validateRuleDefinition();
      return PipelineConfigurationUtil.getPipelineFragmentEnvelope(this.stageLibrary, this.credentialStoresTask, this.configuration, fragmentConfig, ruleDefinitions, includeLibraryDefinitions, true, includeStageIcons);
      //return PipelineConfigurationUtil.getPipelineFragmentEnvelope(this.stageLibrary, fragmentConfig, ruleDefinitions, includeLibraryDefinitions, includeStageIcons);
   }

   @Path("/pipelines/addLabels")
   @POST
   @ApiOperation(
      value = "Add labels to multiple Pipelines",
      response = MultiStatusResponseJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"creator", "admin", "datacollector:manager", "datacollector:admin"})
   public Response addLabelsToPipelines(AddLabelsRequestJson addLabelsRequestJson) {
      List labels = addLabelsRequestJson.getLabels();
      List pipelineIds = addLabelsRequestJson.getPipelineNames();
      List successEntities = new ArrayList();
      List errorMessages = new ArrayList();
      Iterator var6 = pipelineIds.iterator();

      while(var6.hasNext()) {
         String pipelineId = (String)var6.next();

         try {
            PipelineConfiguration pipelineConfig = this.store.load(pipelineId, "0");
            Map metadata = pipelineConfig.getMetadata();
            Object objLabels = metadata.get("labels");
            List metaLabels = objLabels == null ? new ArrayList() : (List)objLabels;
            Iterator var12 = labels.iterator();

            while(var12.hasNext()) {
               String label = (String)var12.next();
               if (!((List)metaLabels).contains(label)) {
                  ((List)metaLabels).add(label);
               }
            }

            metadata.put("labels", metaLabels);
            RestAPIUtils.injectPipelineInMDC(pipelineConfig.getInfo().getTitle(), pipelineId);
            PipelineConfigurationValidator validator = (new PipelineConfigurationValidator.Builder()).setStageLibraryTask(this.stageLibrary).setBuildInfo(this.buildInfo).setName(pipelineId).setPipelineConfiguration(pipelineConfig).setUser(this.user).setConnections(new HashMap()).build();
            pipelineConfig = validator.validate();
            this.store.save(this.user, pipelineId, "0", pipelineConfig.getDescription(), pipelineConfig, false);
            successEntities.add(pipelineId);
         } catch (Exception var14) {
            errorMessages.add("Failed adding labels " + labels + " to pipeline: " + pipelineId + ". Error: " + var14.getMessage());
         }
      }

      return Response.status(207).type("application/json").entity(new MultiStatusResponseJson(successEntities, errorMessages)).build();
   }

   private boolean isRemotePipeline(PipelineState state) {
      Object isRemote = state.getAttributes().get("IS_REMOTE_PIPELINE");
      return isRemote != null && (Boolean)isRemote;
   }

   @GET
   @Path("/pipelines/executable")
   @Produces({"application/octet-stream"})
   @RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin"})
   @ApiOperation(
      value = "Generate Edge Executable",
      hidden = true,
      authorizations = {@Authorization("basic")}
   )
   public Response getEdgeExecutable(@QueryParam("edgeOs") @DefaultValue("darwin") String edgeOs, @QueryParam("edgeArch") @DefaultValue("amd64") String edgeArch, @QueryParam("pipelineIds") String pipelineIds) throws PipelineException {
      String[] pipelineIdArr = pipelineIds.split(",");
      List pipelineConfigurationList = new ArrayList();
      String[] var6 = pipelineIdArr;
      int var7 = pipelineIdArr.length;

      for(int var8 = 0; var8 < var7; ++var8) {
         String pipelineId = var6[var8];
         PipelineConfiguration pipelineConfiguration = this.store.load(pipelineId, "0");
         PipelineConfigBean pipelineConfigBean = PipelineBeanCreator.get().create(pipelineConfiguration, new ArrayList(), null, null, null);
         if (!pipelineConfigBean.executionMode.equals(ExecutionMode.EDGE)) {
            throw new PipelineException(ContainerError.CONTAINER_01600, new Object[]{pipelineConfigBean.executionMode});
         }

         pipelineConfigurationList.add(BeanHelper.wrapPipelineConfiguration(pipelineConfiguration));
      }

      EdgeExecutableStreamingOutput streamingOutput = new EdgeExecutableStreamingOutput(this.runtimeInfo, edgeOs, edgeArch, pipelineConfigurationList);
      return Response.ok(streamingOutput).header("Content-Disposition", "attachment; filename=\"" + streamingOutput.getFileName() + "\"").build();
   }

   @POST
   @Path("/pipelines/publishToEdge")
   @RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin"})
   @ApiOperation(
      value = "Upload pipelines to Data Collector Edge",
      authorizations = {@Authorization("basic")}
   )
   public Response uploadToEdge(Map publishInfo) throws PipelineException {
      String edgeHttpUrl = (String)publishInfo.get("edgeHttpUrl");
      List pipelineIds = (List)publishInfo.get("pipelineIds");
      Iterator var4 = pipelineIds.iterator();

      while(var4.hasNext()) {
         String pipelineId = (String)var4.next();
         PipelineConfiguration pipelineConfiguration = this.store.load(pipelineId, "0");
         EdgeUtil.publishEdgePipeline(pipelineConfiguration, edgeHttpUrl);
      }

      return Response.ok().build();
   }

   @POST
   @Path("/pipelines/downloadFromEdge")
   @RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin"})
   @ApiOperation(
      value = "Download all pipelines from Data Collector Edge",
      authorizations = {@Authorization("basic")}
   )
   public Response downloadFromEdge(String edgeHttpUrl) throws PipelineException {
      List successEntities = new ArrayList();
      List errorMessages = new ArrayList();
      List<PipelineInfo> pipelineInfoList = EdgeUtil.getEdgePipelines(edgeHttpUrl);
      pipelineInfoList.forEach((pipelineInfo) -> {
         try {
            PipelineConfigurationJson pipelineConfigurationJson = EdgeUtil.getEdgePipeline(edgeHttpUrl, pipelineInfo.getPipelineId());
            if (pipelineConfigurationJson != null) {
               PipelineConfiguration pipelineConfig = BeanHelper.unwrapPipelineConfiguration(pipelineConfigurationJson);
               PipelineConfigurationValidator validator = (new PipelineConfigurationValidator.Builder()).setStageLibraryTask(this.stageLibrary).setBuildInfo(this.buildInfo).setName(pipelineConfig.getPipelineId()).setPipelineConfiguration(pipelineConfig).setUser(this.user).setConnections(new HashMap()).build();
               pipelineConfig = validator.validate();
               PipelineConfiguration newPipelineConfig = this.store.create(this.user, pipelineConfig.getPipelineId(), pipelineConfig.getTitle(), pipelineConfig.getDescription(), false, false, new HashMap());
               pipelineConfig.setUuid(newPipelineConfig.getUuid());
               pipelineConfig.setPipelineId(newPipelineConfig.getPipelineId());
               pipelineConfig = this.store.save(this.user, pipelineConfig.getPipelineId(), pipelineInfo.getLastRev(), pipelineConfig.getDescription(), pipelineConfig, false);
               successEntities.add(BeanHelper.wrapPipelineInfo(pipelineConfig.getInfo()));
            }
         } catch (PipelineException var9) {
            errorMessages.add(Utils.format("Failed to download Pipeline Title: {}. Error: {} ", new Object[]{pipelineInfo.getTitle(), var9.getMessage()}));
         }

      });
      return Response.status(207).type("application/json").entity(new MultiStatusResponseJson(successEntities, errorMessages)).build();
   }

   private List createWithNewConfig(List configs, Map replacement) {
      List newConfigurations = new ArrayList();
      Iterator var4 = configs.iterator();

      while(var4.hasNext()) {
         Config candidate = (Config)var4.next();
         newConfigurations.add((Config)replacement.getOrDefault(candidate.getName(), candidate));
      }

      return newConfigurations;
   }

   @Path("/detachedstage")
   @GET
   @ApiOperation(
      value = "Returns empty envelope for detached stage.",
      response = DetachedStageConfigurationJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin"})
   public Response createDetachedStageEnvelope() {
      DetachedStageConfigurationJson detachedStage = new DetachedStageConfigurationJson(new DetachedStageConfiguration());
      return Response.ok().entity(detachedStage).build();
   }

   @Path("/detachedstage")
   @POST
   @ApiOperation(
      value = "Validates given detached stage and performs any necessary upgrade.",
      response = DetachedStageConfigurationJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Consumes({"application/json"})
   @Produces({"application/json"})
   @RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin"})
   public Response validateDetachedStage(@ApiParam(name = "stage",required = true) DetachedStageConfigurationJson detachedStage) {
      DetachedStageConfiguration stageConf = detachedStage.getDetachedStageConfiguration();
      DetachedStageValidator validator = new DetachedStageValidator(this.stageLibrary, stageConf);
      return Response.ok().entity(new DetachedStageConfigurationJson(validator.validate())).build();
   }

   @Path("/detachedconnection")
   @POST
   @ApiOperation(
      value = "Validates given detached connection and performs any necessary upgrade.",
      response = DetachedConnectionConfigurationJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Consumes({"application/json"})
   @Produces({"application/json"})
   @RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin"})
   public Response validateDetachedConnection(@ApiParam(name = "connection",required = true) DetachedConnectionConfigurationJson detachedConnection, @QueryParam("forceUpgrade") @DefaultValue("false") boolean forceUpgrade) {
      DetachedConnectionConfiguration connectionConf = detachedConnection.getDetachedConnectionConfiguration();
      DetachedConnectionValidator validator = new DetachedConnectionValidator(this.stageLibrary, connectionConf);
      DetachedConnectionConfiguration detachedConnConf = validator.validate(forceUpgrade);
      return Response.ok().entity(new DetachedConnectionConfigurationJson(detachedConnConf)).build();
   }

   private void setStreamingModeDefaults(PipelineConfiguration pipelineConfig) {
      List maxExecutorConfigsDefault = new ArrayList();
      int maxExecutors = ActivationUtil.getMaxExecutors(this.activation);
      if (maxExecutors > 0) {
         Map sparkConfigs = ImmutableMap.of("key", "spark.dynamicAllocation.maxExecutors", "value", String.valueOf(maxExecutors));
         maxExecutorConfigsDefault.add(sparkConfigs);
      }

      List sparkConfigsDefault = ImmutableList.builder().add(ImmutableMap.of("key", "spark.driver.memory", "value", "2G")).add(ImmutableMap.of("key", "spark.driver.cores", "value", "1")).add(ImmutableMap.of("key", "spark.executor.memory", "value", "2G")).add(ImmutableMap.of("key", "spark.executor.cores", "value", "1")).add(ImmutableMap.of("key", "spark.dynamicAllocation.enabled", "value", "true")).add(ImmutableMap.of("key", "spark.shuffle.service.enabled", "value", "true")).add(ImmutableMap.of("key", "spark.dynamicAllocation.minExecutors", "value", "1")).addAll(maxExecutorConfigsDefault).build();
      Map replacementConfigs = ImmutableMap.builder().put("executionMode", new Config("executionMode", ExecutionMode.BATCH.name())).put("sparkConfigs", new Config("sparkConfigs", sparkConfigsDefault)).put("logLevel", new Config("logLevel", "ERROR")).put("statsAggregatorStage", new Config("statsAggregatorStage", "streamsets-spark-basic-lib::com_streamsets_pipeline_stage_destination_devnull_StatsDpmDirectlyDTarget::1")).build();
      List newConfigs = this.createWithNewConfig(pipelineConfig.getConfiguration(), replacementConfigs);
      pipelineConfig.setConfiguration(newConfigs);
   }
}
