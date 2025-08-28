package com.streamsets.datacollector.restapi;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.base.Strings;
import com.google.common.collect.Collections2;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.streamsets.datacollector.activation.Activation;
import com.streamsets.datacollector.config.*;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.creation.PipelineFragmentConfigBean;
import com.streamsets.datacollector.credential.CredentialStoresTask;
import com.streamsets.datacollector.execution.Manager;
import com.streamsets.datacollector.execution.PipelineState;
import com.streamsets.datacollector.execution.PipelineStatus;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.main.UserGroupManager;
import com.streamsets.datacollector.masking.PIIMasker;
import com.streamsets.datacollector.restapi.bean.*;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.store.AclStoreTask;
import com.streamsets.datacollector.store.FragmentStoreTask;
import com.streamsets.datacollector.store.PipelineInfo;
import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.datacollector.store.impl.AclFragmentStoreTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.*;
import com.streamsets.datacollector.validation.*;
import com.streamsets.lib.security.http.SSOPrincipal;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.impl.Utils;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import io.swagger.annotations.Authorization;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.io.IOUtils;
import org.glassfish.jersey.media.multipart.FormDataParam;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.annotation.security.DenyAll;
import javax.annotation.security.PermitAll;
import javax.annotation.security.RolesAllowed;
import javax.inject.Inject;
import javax.validation.constraints.NotNull;
import javax.ws.rs.*;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.core.*;
import javax.ws.rs.core.Response.Status;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.security.Principal;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

@Path("/v1")
@Api("fstore")
@DenyAll
@RequiresCredentialsDeployed
public class FragmentStoreResource {
   private static final String HIGH_BAD_RECORDS_ID = "badRecordsAlertID";
   private static final String HIGH_BAD_RECORDS_TEXT = "High incidence of Error Records";
   private static final String HIGH_BAD_RECORDS_METRIC_ID = "fragment.batchErrorRecords.counter";
   private static final String HIGH_BAD_RECORDS_CONDITION = "${value() > 100}";
   private static final String HIGH_STAGE_ERRORS_ID = "stageErrorAlertID";
   private static final String HIGH_STAGE_ERRORS_TEXT = "High incidence of Stage Errors";
   private static final String HIGH_STAGE_ERRORS_METRIC_ID = "fragment.batchErrorMessages.counter";
   private static final String HIGH_STAGE_ERRORS_CONDITION = "${value() > 100}";
   private static final String FRAGMENT_IDLE_ID = "idleGaugeID";
   private static final String FRAGMENT_IDLE_TEXT = "Fragment is Idle";
   private static final String FRAGMENT_IDLE_METRIC_ID = "RuntimeStatsGauge.gauge";
   private static final String FRAGMENT_IDLE_CONDITION = "${time:now() - value() > 120000}";
   private static final String BATCH_TIME_ID = "batchTimeAlertID";
   private static final String BATCH_TIME_TEXT = "Batch taking more time to process";
   private static final String BATCH_TIME_METRIC_ID = "RuntimeStatsGauge.gauge";
   private static final String BATCH_TIME_CONDITION = "${value() > 200}";
   private static final String DPM_FRAGMENT_ID = "dpm.fragment.id";
   private static final String DATA_COLLECTOR_EDGE = "DATA_COLLECTOR_EDGE";
   private static final String STREAMING_MODE = "STREAMING";
   private static final String MICROSERVICE = "MICROSERVICE";
   private static final String SYSTEM_ALL_FRAGMENTS = "system:allFragments";
   private static final String SYSTEM_SAMPLE_FRAGMENTS = "system:sampleFragments";
   private static final String SYSTEM_EDGE_FRAGMENTS = "system:edgeFragments";
   private static final String SYSTEM_MICROSERVICE_FRAGMENTS = "system:microServiceFragments";
   private static final String SYSTEM_PUBLISHED_FRAGMENTS = "system:publishedFragments";
   private static final String SYSTEM_DPM_CONTROLLED_FRAGMENTS = "system:dpmControlledFragments";
   private static final String SYSTEM_LOCAL_FRAGMENTS = "system:localFragments";
   private static final String SYSTEM_RUNNING_FRAGMENTS = "system:runningFragments";
   private static final String SYSTEM_NON_RUNNING_FRAGMENTS = "system:nonRunningFragments";
   private static final String SYSTEM_INVALID_FRAGMENTS = "system:invalidFragments";
   private static final String SYSTEM_ERROR_FRAGMENTS = "system:errorFragments";
   private static final String SHARED_WITH_ME_FRAGMENTS = "system:sharedWithMeFragments";
   private static final String SAMPLE_MICROSERVICE_FRAGMENT = "sampleMicroserviceFragment.json";
   private static final String FRAGMENT_IDS = "fragmentIds";
   private static final List<String> SYSTEM_FRAGMENT_LABELS = ImmutableList.of("system:allFragments", "system:sampleFragments", "system:edgeFragments", "system:microServiceFragments", "system:runningFragments", "system:nonRunningFragments", "system:invalidFragments", "system:errorFragments", "system:sharedWithMeFragments");
   private static final List DPM_ENABLED_SYSTEM_FRAGMENT_LABELS = ImmutableList.of("system:allFragments", "system:sampleFragments", "system:publishedFragments", "system:dpmControlledFragments", "system:localFragments", "system:edgeFragments", "system:microServiceFragments", "system:runningFragments", "system:nonRunningFragments", "system:invalidFragments", "system:errorFragments", "system:sharedWithMeFragments", new String[0]);
   private static final Logger LOG = LoggerFactory.getLogger(FragmentStoreResource.class);
   private static final String CONNECTIONS_METADATA_JSON_FILE = "connections_metadata.json";
   private final RuntimeInfo runtimeInfo;
   private final BuildInfo buildInfo;
   private final Configuration configuration;
   private final Manager manager;
   private final FragmentStoreTask store;
   private final StageLibraryTask stageLibrary;
   private final CredentialStoresTask credentialStoresTask;
   private final URI uri;
   private final String user;
   private final Activation activation;

   @Inject
   public FragmentStoreResource(URI uri, Principal principal, StageLibraryTask stageLibrary, CredentialStoresTask credentialStoresTask, FragmentStoreTask store, RuntimeInfo runtimeInfo, BuildInfo buildInfo, Configuration configuration, Manager manager, UserGroupManager userGroupManager, AclStoreTask aclStore, Activation activation) {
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
         this.store = new AclFragmentStoreTask(store, aclStore, currentUser);
      } else {
         this.store = store;
      }
   }

   @Path("/fragments/count")
   @GET
   @ApiOperation(
      value = "Returns total Fragments count",
      response = Map.class,
      responseContainer = "List",
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   public Response getFragmentsCount() throws PipelineStoreException {
      return Response.ok().type("application/json").entity(ImmutableMap.of("count", this.store.getFragments().size())).build();
   }

   @Path("/fragments/systemLabels")
   @GET
   @ApiOperation(
      value = "Returns System Fragment Labels",
      response = List.class,
      responseContainer = "List",
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   public Response getSystemFragmentLabels() {
      return Response.ok().type("application/json").entity(this.runtimeInfo.isDPMEnabled() ? DPM_ENABLED_SYSTEM_FRAGMENT_LABELS : SYSTEM_FRAGMENT_LABELS).build();
   }

   @Path("/fragments/labels")
   @GET
   @ApiOperation(
      value = "Returns all Fragment labels",
      response = List.class,
      responseContainer = "List",
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   public Response getFragmentLabels() throws PipelineStoreException {
      List fragmentInfoList = this.store.getFragments();
      Set fragmentLabels = new HashSet();
      Iterator var3 = fragmentInfoList.iterator();

      while(var3.hasNext()) {
         PipelineInfo fragmentInfo = (PipelineInfo)var3.next();
         Map metadata = fragmentInfo.getMetadata();
         if (metadata != null && metadata.containsKey("labels")) {
            List labels = (List)metadata.get("labels");
            fragmentLabels.addAll(labels);
         }
      }

      return Response.ok().type("application/json").entity(fragmentLabels).build();
   }

   @Path("/fragments")
   @GET
   @ApiOperation(
      value = "Returns all Fragment Configuration Info",
      response = PipelineInfoJson.class,
      responseContainer = "List",
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   public Response getFragments(@QueryParam("filterText") @DefaultValue("") String filterText, @QueryParam("label") String label, @QueryParam("offset") @DefaultValue("0") int offset, @QueryParam("len") @DefaultValue("-1") int len, @QueryParam("orderBy") @DefaultValue("NAME") PipelineOrderByFields orderBy, @QueryParam("order") @DefaultValue("ASC") Order order, @QueryParam("includeStatus") @DefaultValue("false") boolean includeStatus) throws PipelineException {
      RestAPIUtils.injectPipelineInMDC("*");
      List<PipelineInfo> fragmentInfoList;
      if ("system:sampleFragments".equals(label)) {
         fragmentInfoList = this.store.getSampleFragments();
      } else {
         fragmentInfoList = (List)this.store.getFragments().stream().filter((p) -> {
            boolean includeInList = true;

            try {
               this.manager.getPipelineState(p.getPipelineId(), p.getLastRev());
            } catch (Exception var4) {
               LOG.error(Utils.format("State file not found for fragment {}", new Object[]{p.getTitle()}), var4);
               includeInList = false;
            }

            return includeInList;
         }).collect(Collectors.toList());
      }

      Map fragmentStateCache = new HashMap();
      Collection filteredCollection = Collections2.filter(fragmentInfoList, (fragmentInfo) -> {
         String title = fragmentInfo.getTitle() != null ? fragmentInfo.getTitle() : fragmentInfo.getPipelineId();
         if (filterText != null && !title.toLowerCase().contains(filterText.toLowerCase())) {
            return false;
         } else {
            if (label != null) {
               try {
                  Map metadata = fragmentInfo.getMetadata();
                  PipelineState state;
                  switch (label) {
                     case "system:allFragments":
                     case "system:sampleFragments":
                        return true;
                     case "system:edgeFragments":
                        state = this.manager.getPipelineState(fragmentInfo.getPipelineId(), fragmentInfo.getLastRev());
                        fragmentStateCache.put(fragmentInfo.getPipelineId(), state);
                        return state.getExecutionMode().equals(ExecutionMode.EDGE);
                     case "system:microServiceFragments":
                        return metadata != null && metadata.containsKey("MICROSERVICE");
                     case "system:runningFragments":
                        state = this.manager.getPipelineState(fragmentInfo.getPipelineId(), fragmentInfo.getLastRev());
                        fragmentStateCache.put(fragmentInfo.getPipelineId(), state);
                        return state.getStatus().isActive();
                     case "system:nonRunningFragments":
                        state = this.manager.getPipelineState(fragmentInfo.getPipelineId(), fragmentInfo.getLastRev());
                        fragmentStateCache.put(fragmentInfo.getPipelineId(), state);
                        return !state.getStatus().isActive();
                     case "system:invalidFragments":
                        return !fragmentInfo.isValid();
                     case "system:errorFragments":
                        state = this.manager.getPipelineState(fragmentInfo.getPipelineId(), fragmentInfo.getLastRev());
                        fragmentStateCache.put(fragmentInfo.getPipelineId(), state);
                        PipelineStatus status = state.getStatus();
                        return status == PipelineStatus.START_ERROR || status == PipelineStatus.RUNNING_ERROR || status == PipelineStatus.RUN_ERROR || status == PipelineStatus.CONNECT_ERROR;
                     case "system:publishedFragments":
                        state = this.manager.getPipelineState(fragmentInfo.getPipelineId(), fragmentInfo.getLastRev());
                        fragmentStateCache.put(fragmentInfo.getPipelineId(), state);
                        return !this.isRemoteFragment(state) && metadata != null && metadata.containsKey("dpm.fragment.id");
                     case "system:dpmControlledFragments":
                        state = this.manager.getPipelineState(fragmentInfo.getPipelineId(), fragmentInfo.getLastRev());
                        fragmentStateCache.put(fragmentInfo.getPipelineId(), state);
                        return this.isRemoteFragment(state);
                     case "system:localFragments":
                        return metadata == null || !metadata.containsKey("dpm.fragment.id");
                     case "system:sharedWithMeFragments":
                        return !fragmentInfo.getCreator().equals(this.user);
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
                  if (fragmentStateCache.containsKey(p1.getPipelineId())) {
                     p1Statex = (PipelineState)fragmentStateCache.get(p1.getPipelineId());
                  } else {
                     p1Statex = this.manager.getPipelineState(p1.getPipelineId(), p1.getLastRev());
                     fragmentStateCache.put(p1.getPipelineId(), p1Statex);
                  }

                  if (fragmentStateCache.containsKey(p2.getPipelineId())) {
                     p2State = (PipelineState)fragmentStateCache.get(p2.getPipelineId());
                  } else {
                     p2State = this.manager.getPipelineState(p2.getPipelineId(), p2.getLastRev());
                     fragmentStateCache.put(p2.getPipelineId(), p2State);
                  }

                  if (p1Statex != null && p2State != null) {
                     return p1Statex.getStatus().compareTo(p2State.getStatus());
                  }
               } catch (PipelineException var8) {
                  LOG.debug("Failed to get Fragment State - " + var8.getLocalizedMessage());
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
            if (!"system:sampleFragments".equals(label)) {
               Iterator var16 = subList.iterator();

               while(var16.hasNext()) {
                  PipelineInfoJson fragmentInfoJson = (PipelineInfoJson)var16.next();
                  PipelineState state = (PipelineState)fragmentStateCache.get(fragmentInfoJson.getPipelineId());
                  if (state == null) {
                     state = this.manager.getPipelineState(fragmentInfoJson.getPipelineId(), fragmentInfoJson.getLastRev());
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

   @Path("/fragments/delete")
   @POST
   @ApiOperation(
      value = "Deletes Fragments",
      response = PipelineInfoJson.class,
      responseContainer = "List",
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   //@RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin"})
   @PermitAll
   public Response deleteFragments(List fragmentIds, @Context SecurityContext context) throws PipelineException {
      RestAPIUtils.injectPipelineInMDC("*");
      Iterator var3 = fragmentIds.iterator();

      while(var3.hasNext()) {
         String fragmentId = (String)var3.next();
         if (this.store.isRemoteFragment(fragmentId, "0") && !context.isUserInRole("admin") && !context.isUserInRole("datacollector:admin")) {
            throw new PipelineException(ContainerError.CONTAINER_01101, new Object[]{"DELETE_FRAGMENT", fragmentId});
         }

         this.store.deleteRules(fragmentId);
         this.store.delete(fragmentId);
      }

      return Response.ok().build();
   }

   @Path("/fragments/deleteByFiltering")
   @POST
   @ApiOperation(
      value = "Deletes filtered Fragments",
      response = PipelineInfoJson.class,
      responseContainer = "List",
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   //@RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin"})
   @PermitAll
   public Response deleteFragmentsByFiltering(@QueryParam("filterText") @DefaultValue("") String filterText, @QueryParam("label") String label, @Context SecurityContext context) throws PipelineException {
      RestAPIUtils.injectPipelineInMDC("*");
      List fragmentInfoList = this.store.getFragments();
      List deletefragmentIds = new ArrayList();
      Iterator var6 = fragmentInfoList.iterator();

      while(true) {
         PipelineInfo fragmentInfo;
         do {
            while(true) {
               do {
                  if (!var6.hasNext()) {
                     return Response.ok().entity(deletefragmentIds).build();
                  }

                  fragmentInfo = (PipelineInfo)var6.next();
               } while(filterText != null && !fragmentInfo.getPipelineId().toLowerCase().contains(filterText.toLowerCase()));

               if (label == null) {
                  break;
               }

               Map metadata = fragmentInfo.getMetadata();
               if (metadata != null && metadata.containsKey("labels")) {
                  List labels = (List)metadata.get("labels");
                  if (!labels.contains(label)) {
                     continue;
                  }
                  break;
               }
            }
         } while(this.store.isRemoteFragment(fragmentInfo.getPipelineId(), "0") && !context.isUserInRole("admin") && !context.isUserInRole("datacollector:admin"));

         this.store.deleteRules(fragmentInfo.getPipelineId());
         this.store.delete(fragmentInfo.getPipelineId());
         deletefragmentIds.add(fragmentInfo.getPipelineId());
      }
   }

   @Path("/fragments/import")
   @POST
   @ApiOperation(
      value = "Import Fragments from compressed archive",
      authorizations = {@Authorization("basic")}
   )
   @Consumes({"multipart/form-data"})
   //@RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin"})
   @PermitAll
   public Response importFragments(@FormDataParam("file") InputStream uploadedInputStream, @QueryParam("encryptCredentials") @DefaultValue("false") boolean encryptCredentials, @Context SecurityContext context) throws IOException {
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
                  String fragmentEnvelopeString = IOUtils.toString(zipInputStream);
                  PipelineFragmentEnvelopeJson envelope = (PipelineFragmentEnvelopeJson)objectMapper.readValue(fragmentEnvelopeString, PipelineFragmentEnvelopeJson.class);
                  this.importFragmentEnvelope(envelope.getPipelineFragmentConfig().getTitle(), "0", false, true, envelope, false, false, encryptCredentials, false);
                  successEntities.add(envelope.getPipelineFragmentConfig().getInfo());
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

   @Path("/fragments/export")
   @POST
   @ApiOperation(
      value = "Export Fragments in single compressed archive",
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/octet-stream"})
   @PermitAll
   public Response exportFragments(List fragmentIds, @QueryParam("includeLibraryDefinitions") @DefaultValue("false") boolean includeLibraryDefinitions, @QueryParam("includePlainTextCredentials") @DefaultValue("true") boolean includePlainTextCredentials, @QueryParam("includeStageIcons") @DefaultValue("true") boolean includeStageIcons, @Context SecurityContext context) {
      RestAPIUtils.injectPipelineInMDC("*");
      String fileName = "fragments.zip";
      StreamingOutput streamingOutput = (output) -> {
         ZipOutputStream fragmentZip = new ZipOutputStream(new BufferedOutputStream(output));
         Iterator var7 = fragmentIds.iterator();

         while(var7.hasNext()) {
            String fragmentId = (String)var7.next();

            try {
               PipelineFragmentConfiguration fragmentConfig = this.store.load(fragmentId, "0");
               RuleDefinitions ruleDefinitions = this.store.retrieveRules(fragmentId, "0");
               PipelineFragmentEnvelopeJson fragmentEnvelope = PipelineConfigurationUtil.getPipelineFragmentEnvelope(this.stageLibrary, this.credentialStoresTask, this.configuration, fragmentConfig, ruleDefinitions, includeLibraryDefinitions, includePlainTextCredentials, includeStageIcons);
               fragmentZip.putNextEntry(new ZipEntry(fragmentConfig.getPipelineId() + ".json"));
               fragmentZip.write(ObjectMapperFactory.get().writeValueAsString(fragmentEnvelope).getBytes());
               fragmentZip.closeEntry();
            } catch (Exception var12) {
               LOG.error("Failed to export fragment: {}", var12.getMessage());
            }
         }

         fragmentZip.close();
      };
      return Response.ok(streamingOutput).header("Content-Disposition", "attachment; filename=\"" + fileName + "\"").build();
   }

   @Path("/fragment/{fragmentId}")
   @GET
   @ApiOperation(
      value = "Find Fragment Configuration by name and revision",
      response = PipelineFragmentConfigurationJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   public Response getPipelineInfo(@PathParam("fragmentId") String name, @QueryParam("rev") @DefaultValue("0") String rev, @QueryParam("get") @DefaultValue("fragment") String get, @QueryParam("attachment") @DefaultValue("false") Boolean attachment) throws PipelineException {
      if (!get.equals("sampleFragment")) {
         PipelineInfo fragmentInfo = this.store.getInfo(name);
         RestAPIUtils.injectPipelineInMDC(fragmentInfo.getTitle(), fragmentInfo.getPipelineId());
      }

      String title = name;
      Object data;
      switch (get) {
         case "fragment":
            PipelineFragmentConfiguration fragment = this.store.load(name, rev);
            PipelineFragmentConfigurationValidator validator = (new PipelineFragmentConfigurationValidator.Builder()).setStageLibraryTask(this.stageLibrary).setBuildInfo(this.buildInfo).setName(name).setPipelineFragmentConfiguration(fragment).setUser(this.user).setConnections(new HashMap()).build();
            fragment = validator.validate();
            data = BeanHelper.wrapPipelineFragmentConfiguration(fragment);
            title = fragment.getTitle() != null ? fragment.getTitle() : fragment.getInfo().getPipelineId();
            break;
         case "info":
            data = BeanHelper.wrapPipelineInfo(this.store.getInfo(name));
            break;
         case "history":
            data = BeanHelper.wrapPipelineRevInfo(this.store.getHistory(name));
            break;
         case "sampleFragment":
            data = this.store.loadSampleFragment(name);
            break;
         default:
            throw new IllegalArgumentException(Utils.format("Invalid value for parameter 'get': {}", new Object[]{get}));
      }

      if (attachment) {
         Map envelope = new HashMap();
         envelope.put("fragmentConfig", data);
         RuleDefinitions ruleDefinitions = this.store.retrieveRules(name, rev);
         envelope.put("fragmentRules", BeanHelper.wrapRuleDefinitions(ruleDefinitions));
         return Response.ok().header("Content-Disposition", "attachment; filename=\"" + title + ".json\"").type("application/json").entity(envelope).build();
      } else {
         return Response.ok().type("application/json").entity(data).build();
      }
   }

   @Path("/fragment/{fragmentTitle}")
   @PUT
   @ApiOperation(
      value = "Add a new Fragment Configuration to the store",
      response = PipelineFragmentConfigurationJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   //@RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin", "dpm-system"})
   @PermitAll
   public Response createFragment(@PathParam("fragmentTitle") String fragmentTitle, @QueryParam("description") @DefaultValue("") String description, @QueryParam("autoGenerateFragmentId") @DefaultValue("false") boolean autoGenerateFragmentId, @QueryParam("draft") @DefaultValue("false") boolean draft, @QueryParam("fragmentType") @DefaultValue("DATA_COLLECTOR") String fragmentType, @QueryParam("fragmentLabel") @DefaultValue("") String fragmentLabel) throws PipelineException, IOException {
      String fragmentId = fragmentTitle;
      if (autoGenerateFragmentId) {
         fragmentId = PipelineConfigurationUtil.generatePipelineId(fragmentTitle);
      }

      RestAPIUtils.injectPipelineInMDC(PIIMasker.maskIfNeededByDefaultValue(fragmentTitle) + "/" + PIIMasker.maskIfNeededByHash(fragmentId));
      PipelineFragmentConfiguration fragmentConfig = this.store.create(this.user, fragmentId, fragmentTitle, description, false, draft, new HashMap());
      List newConfigs;
      if (fragmentType.equals("DATA_COLLECTOR_EDGE")) {
         newConfigs = this.createWithNewConfig(fragmentConfig.getConfiguration(), ImmutableMap.of("executionMode", new Config("executionMode", ExecutionMode.EDGE.name())));
         fragmentConfig.setConfiguration(newConfigs);
         if (!draft) {
            fragmentConfig = this.store.save(this.user, fragmentConfig.getPipelineId(), fragmentConfig.getInfo().getLastRev(), fragmentConfig.getDescription(), fragmentConfig, true);
         }
      } else if (fragmentType.equals("STREAMING")) {
         this.setStreamingModeDefaults(fragmentConfig);
         if (!draft) {
            fragmentConfig = this.store.save(this.user, fragmentConfig.getPipelineId(), fragmentConfig.getInfo().getLastRev(), fragmentConfig.getDescription(), fragmentConfig, true);
         }
      } else if (fragmentType.equals("MICROSERVICE")) {
         ClassLoader classLoader = FragmentStoreResource.class.getClassLoader();
         InputStream inputStream = classLoader.getResourceAsStream("sampleMicroserviceFragment.json");

         try {
            PipelineFragmentEnvelopeJson microServiceTemplateJson = (PipelineFragmentEnvelopeJson)ObjectMapperFactory.get().readValue(inputStream, PipelineFragmentEnvelopeJson.class);
            PipelineFragmentConfiguration microServiceTemplate = BeanHelper.unwrapPipelineFragmentConfiguration(microServiceTemplateJson.getPipelineFragmentConfig());
            microServiceTemplate.setUuid(fragmentConfig.getUuid());
            microServiceTemplate.setTitle(fragmentConfig.getTitle());
            microServiceTemplate.setPipelineId(fragmentConfig.getPipelineId());
            if (microServiceTemplate.getMetadata() == null) {
               microServiceTemplate.setMetadata(new HashMap());
            }

            microServiceTemplate.getMetadata().put("MICROSERVICE", true);
            if (!draft) {
               fragmentConfig = this.store.save(this.user, fragmentConfig.getPipelineId(), fragmentConfig.getInfo().getLastRev(), microServiceTemplate.getDescription(), microServiceTemplate, false);
            } else {
               microServiceTemplate.setInfo(fragmentConfig.getInfo());
               fragmentConfig = microServiceTemplate;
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

      if (this.runtimeInfo != null && this.runtimeInfo.isDPMEnabled() && "streamflake".equalsIgnoreCase(this.runtimeInfo.getComponentType()) && this.configuration.get("fragment.config.snowflake.connection", Boolean.FALSE)) {
         newConfigs = this.createWithNewConfig(fragmentConfig.getConfiguration(), ImmutableMap.of("useSnowflakeConnection", new Config("useSnowflakeConnection", "true")));
         fragmentConfig.setConfiguration(newConfigs);
         if (!draft) {
            fragmentConfig = this.store.save(this.user, fragmentConfig.getPipelineId(), fragmentConfig.getInfo().getLastRev(), fragmentConfig.getDescription(), fragmentConfig, true);
         }
      }

      RuleDefinitions ruleDefinitions = new RuleDefinitions(3, 3, createMetricsRuleDefinitions(System.currentTimeMillis()), Collections.emptyList(), Collections.emptyList(), Collections.emptyList(), null, this.stageLibrary.getPipelineRules().getPipelineRulesDefaultConfigs());
      this.store.storeRules(fragmentId, "0", ruleDefinitions, draft);
      if (!fragmentLabel.isEmpty()) {
         Map metadata = fragmentConfig.getMetadata();
         metadata = metadata == null ? new HashMap() : metadata;
         Object objLabels = ((Map)metadata).get("labels");
         List metaLabels = objLabels == null ? new ArrayList() : (List)objLabels;
         ((List)metaLabels).add(fragmentLabel);
         ((Map)metadata).put("labels", metaLabels);
         this.store.saveMetadata(this.user, fragmentId, "0", (Map)metadata);
      }

      PipelineFragmentConfigurationValidator validator = (new PipelineFragmentConfigurationValidator.Builder()).setStageLibraryTask(this.stageLibrary).setBuildInfo(this.buildInfo).setName(fragmentId).setPipelineFragmentConfiguration(fragmentConfig).setUser(this.user).setConnections(new HashMap()).build();
      fragmentConfig = validator.validate();
      return draft ? Response.created(UriBuilder.fromUri(this.uri).path(fragmentId).build(new Object[0])).entity(PipelineConfigurationUtil.getPipelineFragmentEnvelope(this.stageLibrary, this.credentialStoresTask, this.configuration, fragmentConfig, ruleDefinitions, false, true, false)).build() : Response.created(UriBuilder.fromUri(this.uri).path(fragmentId).build(new Object[0])).entity(BeanHelper.wrapPipelineFragmentConfiguration(fragmentConfig)).build();
   }

   public static @NotNull List createMetricsRuleDefinitions(long timestamp) {
      List metricsRuleDefinitions = new ArrayList();
      metricsRuleDefinitions.add(new MetricsRuleDefinition("badRecordsAlertID", "High incidence of Error Records", "fragment.batchErrorRecords.counter", MetricType.COUNTER, MetricElement.COUNTER_COUNT, "${value() > 100}", false, false, timestamp));
      metricsRuleDefinitions.add(new MetricsRuleDefinition("stageErrorAlertID", "High incidence of Stage Errors", "fragment.batchErrorMessages.counter", MetricType.COUNTER, MetricElement.COUNTER_COUNT, "${value() > 100}", false, false, timestamp));
      metricsRuleDefinitions.add(new MetricsRuleDefinition("idleGaugeID", "Fragment is Idle", "RuntimeStatsGauge.gauge", MetricType.GAUGE, MetricElement.TIME_OF_LAST_RECEIVED_RECORD, "${time:now() - value() > 120000}", false, false, timestamp));
      metricsRuleDefinitions.add(new MetricsRuleDefinition("batchTimeAlertID", "Batch taking more time to process", "RuntimeStatsGauge.gauge", MetricType.GAUGE, MetricElement.CURRENT_BATCH_AGE, "${value() > 200}", false, false, timestamp));
      return metricsRuleDefinitions;
   }

   @Path("/fragment/{fragmentId}")
   @DELETE
   @ApiOperation(
      value = "Delete Fragment Configuration by name",
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   //@RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin", "dpm-system"})
   @PermitAll
   public Response deleteFragment(@PathParam("fragmentId") String name, @Context SecurityContext context) throws PipelineException {
      PipelineInfo fragmentInfo = this.store.getInfo(name);
      RestAPIUtils.injectPipelineInMDC(fragmentInfo.getTitle(), fragmentInfo.getPipelineId());
      if (this.store.isRemoteFragment(name, "0") && !context.isUserInRole("admin") && !context.isUserInRole("datacollector:admin")) {
         throw new PipelineException(ContainerError.CONTAINER_01101, new Object[]{"DELETE_FRAGMENT", name});
      } else {
         this.store.deleteRules(name);
         this.store.delete(name);
         return Response.ok().build();
      }
   }

   @Path("/fragment/{fragmentId}")
   @POST
   @ApiOperation(
      value = "Update an existing Fragment Configuration by name",
      response = PipelineFragmentConfigurationJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Consumes({"application/json"})
   @Produces({"application/json"})
   //@RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin", "dpm-system"})
   @PermitAll
   public Response saveFragment(@PathParam("fragmentId") String name, @QueryParam("rev") @DefaultValue("0") String rev, @QueryParam("description") String description, @QueryParam("encryptCredentials") @DefaultValue("false") boolean encryptCredentials, @ApiParam(name = "fragment",required = true) PipelineFragmentConfigurationJson fragment) throws PipelineException {
      if (this.store.isRemoteFragment(name, rev)) {
         throw new PipelineException(ContainerError.CONTAINER_01101, new Object[]{"SAVE_FRAGMENT", name});
      } else {
         PipelineInfo fragmentInfo = this.store.getInfo(name);
         RestAPIUtils.injectPipelineInMDC(fragmentInfo.getTitle(), fragmentInfo.getPipelineId());
         PipelineFragmentConfiguration fragmentConfig = BeanHelper.unwrapPipelineFragmentConfiguration(fragment);
         PipelineFragmentConfigurationValidator validator = (new PipelineFragmentConfigurationValidator.Builder()).setStageLibraryTask(this.stageLibrary).setBuildInfo(this.buildInfo).setName(name).setPipelineFragmentConfiguration(fragmentConfig).setUser(this.user).setConnections(new HashMap()).build();
         fragmentConfig = validator.validate();
         fragmentConfig = this.store.save(this.user, name, rev, description, fragmentConfig, encryptCredentials);
         return Response.ok().entity(BeanHelper.wrapPipelineFragmentConfiguration(fragmentConfig)).build();
      }
   }

   @Path("/fragment/{fragmentId}/uiInfo")
   @POST
   @ApiOperation(
      value = "",
      hidden = true
   )
   @Consumes({"application/json"})
   @Produces({"application/json"})
   //@RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin", "dpm-system"})
   @PermitAll
   public Response saveUiInfo(@PathParam("fragmentId") String name, @QueryParam("rev") @DefaultValue("0") String rev, Map uiInfo) throws PipelineException {
      PipelineInfo fragmentInfo = this.store.getInfo(name);
      RestAPIUtils.injectPipelineInMDC(fragmentInfo.getTitle(), fragmentInfo.getPipelineId());
      this.store.saveUiInfo(name, rev, uiInfo);
      return Response.ok().build();
   }

   @Path("/fragment/{fragmentId}/metadata")
   @POST
   @ApiOperation(
      value = "",
      hidden = true
   )
   @Consumes({"application/json"})
   @Produces({"application/json"})
   //@RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin", "dpm-system"})
   @PermitAll
   public Response saveMetadata(@PathParam("fragmentId") String name, @QueryParam("rev") @DefaultValue("0") String rev, Map metadata) throws PipelineException {
      PipelineInfo fragmentInfo = this.store.getInfo(name);
      RestAPIUtils.injectPipelineInMDC(fragmentInfo.getTitle(), fragmentInfo.getPipelineId());
      this.store.saveMetadata(this.user, name, rev, metadata);
      return Response.ok().build();
   }

   @Path("/fragment/{fragmentId}/rules")
   @GET
   @ApiOperation(
      value = "Find Fragment Rules by name and revision",
      response = RuleDefinitionsJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   public Response getPipelineRules(@PathParam("fragmentId") String fragmentId, @QueryParam("rev") @DefaultValue("0") String rev) throws PipelineException {
      PipelineInfo fragmentInfo = this.store.getInfo(fragmentId);
      RestAPIUtils.injectPipelineInMDC(fragmentInfo.getTitle(), fragmentInfo.getPipelineId());
      RuleDefinitions ruleDefinitions = this.store.retrieveRules(fragmentId, rev);
      if (ruleDefinitions != null) {
         PipelineFragmentConfiguration fragmentConfiguration = this.store.load(fragmentId, rev);
         PipelineFragmentConfigBean fragmentConfigBean = PipelineBeanCreator.get().createFragment(fragmentConfiguration, new ArrayList(), null, null, null);
         RuleDefinitionValidator ruleDefinitionValidator = new RuleDefinitionValidator(fragmentId, ruleDefinitions, fragmentConfigBean != null ? fragmentConfigBean.constants : null);
         ruleDefinitionValidator.validateRuleDefinition();
      }

      return Response.ok().type("application/json").entity(BeanHelper.wrapRuleDefinitions(ruleDefinitions)).build();
   }

   @Path("/fragment/{fragmentId}/rules")
   @POST
   @ApiOperation(
      value = "Update an existing Fragment Rules by name",
      response = RuleDefinitionsJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   //@RolesAllowed({"creator", "manager", "admin", "datacollector:creator", "datacollector:manager", "datacollector:admin", "dpm-system"})
   @PermitAll
   public Response savePipelineRules(@PathParam("fragmentId") String fragmentId, @QueryParam("rev") @DefaultValue("0") String rev, @ApiParam(name = "fragment",required = true) RuleDefinitionsJson ruleDefinitionsJson) throws PipelineException {
      if (this.store.isRemoteFragment(fragmentId, rev)) {
         throw new PipelineException(ContainerError.CONTAINER_01101, new Object[]{"SAVE_RULES_FRAGMENT", fragmentId});
      } else {
         PipelineInfo fragmentInfo = this.store.getInfo(fragmentId);
         RestAPIUtils.injectPipelineInMDC(fragmentInfo.getTitle(), fragmentInfo.getPipelineId());
         RuleDefinitions ruleDefs = BeanHelper.unwrapRuleDefinitions(ruleDefinitionsJson);
         PipelineFragmentConfiguration fragmentConfiguration = this.store.load(fragmentId, rev);
         PipelineFragmentConfigBean fragmentConfigBean = PipelineBeanCreator.get().createFragment(fragmentConfiguration, new ArrayList(), null, null, null);
         RuleDefinitionValidator ruleDefinitionValidator = new RuleDefinitionValidator(fragmentId, ruleDefs, fragmentConfigBean != null ? fragmentConfigBean.constants : null);
         ruleDefinitionValidator.validateRuleDefinition();
         ruleDefs = this.store.storeRules(fragmentId, rev, ruleDefs, false);
         return Response.ok().type("application/json").entity(BeanHelper.wrapRuleDefinitions(ruleDefs)).build();
      }
   }

   @Path("/fragment/{fragmentId}/export")
   @GET
   @ApiOperation(
      value = "Export Fragment Configuration & Rules by name and revision",
      response = PipelineFragmentEnvelopeJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   public Response exportFragment(@PathParam("fragmentId") String name, @QueryParam("rev") @DefaultValue("0") String rev, @QueryParam("attachment") @DefaultValue("false") Boolean attachment, @QueryParam("includeLibraryDefinitions") @DefaultValue("false") boolean includeLibraryDefinitions, @QueryParam("includePlainTextCredentials") @DefaultValue("true") boolean includePlainTextCredentials, @QueryParam("includeStageIcons") @DefaultValue("true") boolean includeStageIcons) throws PipelineException {
      PipelineInfo fragmentInfo = this.store.getInfo(name);
      RestAPIUtils.injectPipelineInMDC(fragmentInfo.getTitle(), fragmentInfo.getPipelineId());
      PipelineFragmentConfiguration fragmentConfig = this.store.load(name, rev);
      PipelineFragmentConfigurationValidator validator = (new PipelineFragmentConfigurationValidator.Builder()).setStageLibraryTask(this.stageLibrary).setBuildInfo(this.buildInfo).setName(name).setPipelineFragmentConfiguration(fragmentConfig).setUser(this.user).setConnections(new HashMap()).build();
      fragmentConfig = validator.validate();
      RuleDefinitions ruleDefinitions = this.store.retrieveRules(name, rev);
      PipelineFragmentEnvelopeJson fragmentEnvelope = PipelineConfigurationUtil.getPipelineFragmentEnvelope(this.stageLibrary, this.credentialStoresTask, this.configuration, fragmentConfig, ruleDefinitions, includeLibraryDefinitions, includePlainTextCredentials, includeStageIcons);
      if (attachment) {
         String fileName = fragmentConfig.getTitle() != null ? fragmentConfig.getTitle() : fragmentConfig.getInfo().getPipelineId();
         return Response.ok().header("Content-Disposition", "attachment; filename=\"" + fileName + ".json\"").type("application/json").entity(fragmentEnvelope).build();
      } else {
         return Response.ok().type("application/json").entity(fragmentEnvelope).build();
      }
   }

   @Path("/fragment/{fragmentId}/import")
   @POST
   @ApiOperation(
      value = "Import Fragment Configuration & Rules",
      response = PipelineFragmentEnvelopeJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   //@RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin", "dpm-system"})
   @PermitAll
   public Response importFragment(@PathParam("fragmentId") String name, @QueryParam("rev") @DefaultValue("0") String rev, @QueryParam("overwrite") @DefaultValue("false") boolean overwrite, @QueryParam("autoGenerateFragmentId") @DefaultValue("false") boolean autoGenerateFragmentId, @QueryParam("draft") @DefaultValue("false") boolean draft, @QueryParam("includeLibraryDefinitions") @DefaultValue("true") boolean includeLibraryDefinitions, @QueryParam("encryptCredentials") @DefaultValue("false") boolean encryptCredentials, @QueryParam("includeStageIcons") @DefaultValue("true") boolean includeStageIcons, @ApiParam(name = "fragmentEnvelope",required = true) PipelineFragmentEnvelopeJson fragmentEnvelope) throws PipelineException {
      RestAPIUtils.injectPipelineInMDC("*");
      fragmentEnvelope = this.importFragmentEnvelope(name, rev, overwrite, autoGenerateFragmentId, fragmentEnvelope, draft, includeLibraryDefinitions, encryptCredentials, includeStageIcons);
      return Response.ok().type("application/json").entity(fragmentEnvelope).build();
   }

   @Path("/fragment/{fragmentId}/importFromURL")
   @POST
   @ApiOperation(
      value = "Import Fragment Configuration & Rules from HTTP URL",
      response = PipelineFragmentEnvelopeJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   //@RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin", "dpm-system"})
   @PermitAll
   public Response importFragmentFromURL(@PathParam("fragmentId") String name, @QueryParam("rev") @DefaultValue("0") String rev, @QueryParam("fragmentHttpUrl") String fragmentHttpUrl, @QueryParam("overwrite") @DefaultValue("false") boolean overwrite, @QueryParam("autoGenerateFragmentId") @DefaultValue("false") boolean autoGenerateFragmentId, @QueryParam("draft") @DefaultValue("false") boolean draft, @QueryParam("includeLibraryDefinitions") @DefaultValue("true") boolean includeLibraryDefinitions, @QueryParam("encryptCredentials") @DefaultValue("false") boolean encryptCredentials, @QueryParam("includeStageIcons") @DefaultValue("true") boolean includeStageIcons) throws PipelineException, IOException {
      RestAPIUtils.injectPipelineInMDC("*");
      PipelineFragmentEnvelopeJson fragmentEnvelope = this.getFragmentEnvelopeFromFromUrl(fragmentHttpUrl);
      fragmentEnvelope = this.importFragmentEnvelope(name, rev, overwrite, autoGenerateFragmentId, fragmentEnvelope, draft, includeLibraryDefinitions, encryptCredentials, includeStageIcons);
      return Response.ok().type("application/json").entity(fragmentEnvelope).build();
   }

   private PipelineFragmentEnvelopeJson getFragmentEnvelopeFromFromUrl(String fragmentHttpUrl) throws IOException {
      PipelineFragmentEnvelopeJson fragmentEnvelope = null;
      Response response = ClientBuilder.newClient().target(fragmentHttpUrl).request().get();

      try {
         if (response.getStatus() != Status.OK.getStatusCode()) {
            throw new RuntimeException(Utils.format("Failed to fetch fragment from URL '{}' status code '{}': {}", new Object[]{fragmentHttpUrl, response.getStatus(), response.readEntity(String.class)}));
         }

         String responseString = (String)response.readEntity(String.class);
         if (responseString != null && responseString.contains("\"fragmentConfig\"") && responseString.contains("\"fragmentRules\"")) {
            fragmentEnvelope = (PipelineFragmentEnvelopeJson)ObjectMapperFactory.get().readValue(responseString, PipelineFragmentEnvelopeJson.class);
         } else {
            fragmentEnvelope = new PipelineFragmentEnvelopeJson();
            PipelineFragmentConfigurationJson fragmentConfigurationJson = (PipelineFragmentConfigurationJson)ObjectMapperFactory.get().readValue(responseString, PipelineFragmentConfigurationJson.class);
            fragmentEnvelope.setPipelineFragmentConfig(fragmentConfigurationJson);
            RuleDefinitions ruleDefinitions = new RuleDefinitions(3, 3, Collections.emptyList(), Collections.emptyList(), Collections.emptyList(), Collections.emptyList(), null, this.stageLibrary.getPipelineRules().getPipelineRulesDefaultConfigs());
            fragmentEnvelope.setPipelineRules(BeanHelper.wrapRuleDefinitions(ruleDefinitions));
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

      return fragmentEnvelope;
   }

   private PipelineFragmentEnvelopeJson importFragmentEnvelope(String name, String rev, boolean overwrite, boolean autoGenerateFragmentId, PipelineFragmentEnvelopeJson fragmentEnvelope, boolean draft, boolean includeLibraryDefinitions, boolean encryptCredentials, boolean includeStageIcons) throws PipelineException {
      PipelineFragmentConfigurationJson fragmentConfigurationJson = fragmentEnvelope.getPipelineFragmentConfig();
      PipelineFragmentConfiguration fragmentConfig = BeanHelper.unwrapPipelineFragmentConfiguration(fragmentConfigurationJson);
      PipelineFragmentConfigurationValidator validator = (new PipelineFragmentConfigurationValidator.Builder()).setStageLibraryTask(this.stageLibrary).setBuildInfo(this.buildInfo).setName(name).setPipelineFragmentConfiguration(fragmentConfig).setUser(this.user).setConnections(new HashMap()).build();
      fragmentConfig = validator.validate();
      RuleDefinitionsJson ruleDefinitionsJson = fragmentEnvelope.getPipelineRules();
      RuleDefinitions ruleDefinitions = BeanHelper.unwrapRuleDefinitions(ruleDefinitionsJson);
      String label = fragmentConfig.getTitle();
      if (Strings.isNullOrEmpty(label)) {
         label = name;
      }

      PipelineFragmentConfiguration newFragmentConfig;
      if (overwrite) {
         if (!draft && this.store.hasFragment(name)) {
            newFragmentConfig = this.store.load(name, rev);
         } else {
            if (autoGenerateFragmentId) {
               name = PipelineConfigurationUtil.generatePipelineId(label);
            }

            newFragmentConfig = this.store.create(this.user, name, label, fragmentConfig.getDescription(), false, draft, new HashMap());
         }
      } else {
         if (autoGenerateFragmentId) {
            name = PipelineConfigurationUtil.generatePipelineId(label);
         }

         newFragmentConfig = this.store.create(this.user, name, label, fragmentConfig.getDescription(), false, draft, new HashMap());
      }

      if (!draft) {
         RuleDefinitions newRuleDefinitions = this.store.retrieveRules(name, rev);
         ruleDefinitions.setUuid(newRuleDefinitions.getUuid());
         fragmentConfig.setTitle(label);
         fragmentConfig.setUuid(newFragmentConfig.getUuid());
         fragmentConfig.setPipelineId(newFragmentConfig.getPipelineId());
         fragmentConfig = this.store.save(this.user, name, rev, fragmentConfig.getDescription(), fragmentConfig, encryptCredentials);
      }

      PipelineFragmentConfigBean fragmentConfigBean = PipelineBeanCreator.get().createFragment(fragmentConfig, new ArrayList(), null, null, null);
      RuleDefinitionValidator ruleDefinitionValidator = new RuleDefinitionValidator(name, ruleDefinitions, fragmentConfigBean != null ? fragmentConfigBean.constants : null);
      ruleDefinitionValidator.validateRuleDefinition();
      if (!draft) {
         ruleDefinitions = this.store.storeRules(name, rev, ruleDefinitions, false);
      }

      return PipelineConfigurationUtil.getPipelineFragmentEnvelope(this.stageLibrary, this.credentialStoresTask, this.configuration, fragmentConfig, ruleDefinitions, includeLibraryDefinitions, true, includeStageIcons);
   }

   @Path("/fragments/addLabels")
   @POST
   @ApiOperation(
      value = "Add labels to multiple Fragments",
      response = MultiStatusResponseJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   //@RolesAllowed({"creator", "admin", "datacollector:manager", "datacollector:admin"})
   @PermitAll
   public Response addLabelsToFragments(AddLabelsRequestJson addLabelsRequestJson) {
      List labels = addLabelsRequestJson.getLabels();
      List fragmentIds = addLabelsRequestJson.getPipelineNames();
      List successEntities = new ArrayList();
      List errorMessages = new ArrayList();
      Iterator var6 = fragmentIds.iterator();

      while(var6.hasNext()) {
         String fragmentId = (String)var6.next();

         try {
            PipelineFragmentConfiguration fragmentConfig = this.store.load(fragmentId, "0");
            Map metadata = fragmentConfig.getMetadata();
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
            RestAPIUtils.injectPipelineInMDC(fragmentConfig.getInfo().getTitle(), fragmentId);
            PipelineFragmentConfigurationValidator validator = (new PipelineFragmentConfigurationValidator.Builder()).setStageLibraryTask(this.stageLibrary).setBuildInfo(this.buildInfo).setName(fragmentId).setPipelineFragmentConfiguration(fragmentConfig).setUser(this.user).setConnections(new HashMap()).build();
            fragmentConfig = validator.validate();
            this.store.save(this.user, fragmentId, "0", fragmentConfig.getDescription(), fragmentConfig, false);
            successEntities.add(fragmentId);
         } catch (Exception var14) {
            errorMessages.add("Failed adding labels " + labels + " to fragment: " + fragmentId + ". Error: " + var14.getMessage());
         }
      }

      return Response.status(207).type("application/json").entity(new MultiStatusResponseJson(successEntities, errorMessages)).build();
   }

   private boolean isRemoteFragment(PipelineState state) {
      Object isRemote = state.getAttributes().get("IS_REMOTE_FRAGMENT");
      return isRemote != null && (Boolean)isRemote;
   }

   @GET
   @Path("/fragments/executable")
   @Produces({"application/octet-stream"})
   //@RolesAllowed({"creator", "admin", "datacollector:creator", "datacollector:admin"})
   @PermitAll
   @ApiOperation(
      value = "Generate Edge Executable",
      hidden = true,
      authorizations = {@Authorization("basic")}
   )
   public Response getEdgeExecutable(@QueryParam("edgeOs") @DefaultValue("darwin") String edgeOs, @QueryParam("edgeArch") @DefaultValue("amd64") String edgeArch, @QueryParam("fragmentIds") String fragmentIds) throws PipelineException {
      String[] fragmentIdArr = fragmentIds.split(",");
      List fragmentConfigurationList = new ArrayList();
      String[] var6 = fragmentIdArr;
      int var7 = fragmentIdArr.length;

      for(int var8 = 0; var8 < var7; ++var8) {
         String fragmentId = var6[var8];
         PipelineFragmentConfiguration fragmentConfiguration = this.store.load(fragmentId, "0");
         PipelineFragmentConfigBean fragmentConfigBean = PipelineBeanCreator.get().createFragment(fragmentConfiguration, new ArrayList(), null, null, null);
         if (!fragmentConfigBean.executionMode.equals(ExecutionMode.EDGE)) {
            throw new PipelineException(ContainerError.CONTAINER_01600, new Object[]{fragmentConfigBean.executionMode});
         }

         fragmentConfigurationList.add(BeanHelper.wrapPipelineFragmentConfiguration(fragmentConfiguration));
      }

      EdgeExecutableStreamingOutput streamingOutput = new EdgeExecutableStreamingOutput(this.runtimeInfo, edgeOs, edgeArch, fragmentConfigurationList);
      return Response.ok(streamingOutput).header("Content-Disposition", "attachment; filename=\"" + streamingOutput.getFileName() + "\"").build();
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

   private void setStreamingModeDefaults(PipelineFragmentConfiguration fragmentConfig) {
      List maxExecutorConfigsDefault = new ArrayList();
      int maxExecutors = ActivationUtil.getMaxExecutors(this.activation);
      if (maxExecutors > 0) {
         Map sparkConfigs = ImmutableMap.of("key", "spark.dynamicAllocation.maxExecutors", "value", String.valueOf(maxExecutors));
         maxExecutorConfigsDefault.add(sparkConfigs);
      }

      List sparkConfigsDefault = ImmutableList.builder().add(ImmutableMap.of("key", "spark.driver.memory", "value", "2G")).add(ImmutableMap.of("key", "spark.driver.cores", "value", "1")).add(ImmutableMap.of("key", "spark.executor.memory", "value", "2G")).add(ImmutableMap.of("key", "spark.executor.cores", "value", "1")).add(ImmutableMap.of("key", "spark.dynamicAllocation.enabled", "value", "true")).add(ImmutableMap.of("key", "spark.shuffle.service.enabled", "value", "true")).add(ImmutableMap.of("key", "spark.dynamicAllocation.minExecutors", "value", "1")).addAll(maxExecutorConfigsDefault).build();
      Map replacementConfigs = ImmutableMap.builder().put("executionMode", new Config("executionMode", ExecutionMode.BATCH.name())).put("sparkConfigs", new Config("sparkConfigs", sparkConfigsDefault)).put("logLevel", new Config("logLevel", "ERROR")).put("statsAggregatorStage", new Config("statsAggregatorStage", "streamsets-spark-basic-lib::com_streamsets_fragment_stage_destination_devnull_StatsDpmDirectlyDTarget::1")).build();
      List newConfigs = this.createWithNewConfig(fragmentConfig.getConfiguration(), replacementConfigs);
      fragmentConfig.setConfiguration(newConfigs);
   }
}
