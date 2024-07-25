package com.streamsets.datacollector.restapi;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.cluster.TarFileCreator;
import com.streamsets.datacollector.config.ConnectionDefinition;
import com.streamsets.datacollector.config.ServiceDefinition;
import com.streamsets.datacollector.config.StageDefinition;
import com.streamsets.datacollector.config.StageLibraryDefinition;
import com.streamsets.datacollector.definition.ConcreteELDefinitionExtractor;
import com.streamsets.datacollector.el.RuntimeEL;
import com.streamsets.datacollector.execution.alerts.DataRuleEvaluator;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.restapi.bean.*;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.stagelibrary.StageLibraryUtil;
import com.streamsets.datacollector.util.RestException;
import com.streamsets.datacollector.util.Version;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.impl.Utils;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.Authorization;

import java.io.*;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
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
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.StreamingOutput;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;
import org.glassfish.jersey.media.multipart.FormDataContentDisposition;
import org.glassfish.jersey.media.multipart.FormDataParam;

@Path("/v1")
@Api("definitions")
@DenyAll
@RequiresCredentialsDeployed
public class StageLibraryResource {
   private static final String DEFAULT_ICON_FILE = "PipelineDefinition-bundle.properties";
   private static final String PNG_MEDIA_TYPE = "image/png";
   private static final String SVG_MEDIA_TYPE = "image/svg+xml";
   private static final String EMPTY_FILE = ".empty";
   private static final String STAGE_LIB_JARS_DIR = "lib";
   private static final String STAGE_LIB_CONF_DIR = "etc";
   @VisibleForTesting
   static final String STAGES = "stages";
   @VisibleForTesting
   static final String PIPELINE = "pipeline";
   @VisibleForTesting
   static final String RULES_EL_METADATA = "rulesElMetadata";
   @VisibleForTesting
   static final String EL_CONSTANT_DEFS = "elConstantDefinitions";
   @VisibleForTesting
   static final String EL_FUNCTION_DEFS = "elFunctionDefinitions";
   private final StageLibraryTask stageLibrary;
   private final BuildInfo buildInfo;
   private final RuntimeInfo runtimeInfo;
   private final Version sdcVersion;

   @Inject
   public StageLibraryResource(StageLibraryTask stageLibrary, BuildInfo buildInfo, RuntimeInfo runtimeInfo) {
      this.stageLibrary = stageLibrary;
      this.buildInfo = buildInfo;
      this.runtimeInfo = runtimeInfo;
      this.sdcVersion = new Version(buildInfo.getVersion());
   }

   @GET
   @Path("/definitions")
   @ApiOperation(
      value = "Returns pipeline & stage configuration definitions",
      response = DefinitionsJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   public Response getDefinitions(@QueryParam("hideStage") HideStage.Type hideStage, @QueryParam("schemaVersion") String schemaVersion) {
      DefinitionsJson definitions = getDefinitionsJson(this.stageLibrary, hideStage, schemaVersion);
      return Response.ok().type("application/json").entity(definitions).build();
   }

   public static DefinitionsJson getDefinitionsJson(StageLibraryTask stageLibrary, HideStage.Type hideStage, String schemaVersion) {
      DefinitionsJson definitions = new DefinitionsJson();
      List<StageDefinition> stageDefinitions = stageLibrary.getStages();
      if (hideStage != null) {
         stageDefinitions = (List)stageDefinitions.stream().filter((stageDefinition) -> {
            return stageDefinition.getHideStage().contains(hideStage);
         }).collect(Collectors.toList());
      }

      List<StageDefinitionJson> stages = new ArrayList<>(stageDefinitions.size());
      stages.addAll(BeanHelper.wrapStageDefinitions(stageDefinitions));
      definitions.setStages(stages);
      List<PipelineDefinitionJson> pipeline = new ArrayList<>(1);
      pipeline.add(BeanHelper.wrapPipelineDefinition(stageLibrary.getPipeline()));
      definitions.setPipeline(pipeline);
      List<PipelineFragmentDefinitionJson> pipelineFragment = new ArrayList<>(1);
      pipelineFragment.add(BeanHelper.wrapPipelineFragmentDefinition(stageLibrary.getPipelineFragment()));
      definitions.setPipelineFragment(pipelineFragment);
      List<ServiceDefinition> serviceDefinitions = stageLibrary.getServiceDefinitions();
      definitions.setServices(BeanHelper.wrapServiceDefinitions(serviceDefinitions));
      List<PipelineRulesDefinitionJson> pipelineRules = new ArrayList(1);
      pipelineRules.add(BeanHelper.wrapPipelineRulesDefinition(stageLibrary.getPipelineRules()));
      definitions.setPipelineRules(pipelineRules);
      definitions.setRulesElMetadata(DataRuleEvaluator.getELDefinitions());
      Map<String, Object> map = new HashMap<>();
      map.put("elFunctionDefinitions", BeanHelper.wrapElFunctionDefinitionsIdx(ConcreteELDefinitionExtractor.get().getElFunctionsCatalog()));
      map.put("elConstantDefinitions", BeanHelper.wrapElConstantDefinitionsIdx(ConcreteELDefinitionExtractor.get().getELConstantsCatalog()));
      definitions.setElCatalog(map);
      definitions.setRuntimeConfigs(RuntimeEL.getRuntimeConfKeys());
      definitions.setLegacyStageLibs(stageLibrary.getLegacyStageLibs());
      definitions.setEventDefinitions(stageLibrary.getEventDefinitions());
      if (schemaVersion != null && schemaVersion.equals("2")) {
         definitions.setSchemaVersion(schemaVersion);
         definitions.setStageDefinitionMinimalList(stageLibrary.getStageDefinitionMinimalList());
         definitions.setStageDefinitionMap(generateStageDefinitionMap(definitions.getStages()));
         definitions.setStages(Collections.emptyList());
      }

      return definitions;
   }

   private static Map<String, StageDefinitionJson> generateStageDefinitionMap(List<StageDefinitionJson> stageDefinitionJsonList) {
      Map<String, StageDefinitionJson> stageDefinitionMap = new HashMap<>();
      Iterator var2 = stageDefinitionJsonList.iterator();

      while(var2.hasNext()) {
         StageDefinitionJson stageDefinitionJson = (StageDefinitionJson)var2.next();
         String key = stageDefinitionJson.getName() + "::" + stageDefinitionJson.getVersion();
         if (!stageDefinitionMap.containsKey(key)) {
            stageDefinitionMap.put(key, stageDefinitionJson);
         }
      }

      return stageDefinitionMap;
   }

   // get color first then get icon
   @GET
   @Path("/definitions/stages/{library}/{stageName}/icon")
   @ApiOperation(
      value = "Return stage icon for library and stage name",
      response = Object.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"image/svg+xml", "image/png"})
   @PermitAll
   public Response getIcon(@PathParam("library") String library, @PathParam("stageName") String name) {
      StageDefinition stage = (StageDefinition)Utils.checkNotNull(this.stageLibrary.getStage(library, name, false), Utils.formatL("Could not find stage library: {}, name: {}", new Object[]{library, name}));
      String iconFile = "PipelineDefinition-bundle.properties";
      String responseType = "image/svg+xml";
      if (stage.getColor() != null && !stage.getColor().isEmpty()) {
         iconFile = stage.getColor();
      }

      //InputStream resourceAsStream = stage.getStageClassLoader().getResourceAsStream(iconFile);
      String iconFilePath = this.runtimeInfo.getStaticWebDir() + "/assets/color/" + iconFile;

      InputStream resourceAsStream = null;
      try {
         resourceAsStream = new FileInputStream(iconFilePath);
      } catch (FileNotFoundException e) {
         if (stage.getIcon() != null && !stage.getIcon().isEmpty()) {
            iconFile = stage.getIcon();
            resourceAsStream = stage.getStageClassLoader().getResourceAsStream(iconFile);
         }
      }
      if (iconFile.endsWith(".png")) {
         responseType = "image/png";
      }

      return Response.ok().type(responseType).entity(resourceAsStream).build();
   }


   @GET
   @Path("/definitions/stages/{library}/{stageName}/color")
   @ApiOperation(
           value = "Return stage icon for library and stage name",
           response = Object.class,
           authorizations = {@Authorization("basic")}
   )
   @Produces({"image/svg+xml", "image/png"})
   @PermitAll
   public Response getColor(@PathParam("library") String library, @PathParam("stageName") String name) {
      return getIcon(library, name);
   }

   @GET
   @Path("/stageLibraries/list")
   @ApiOperation(
      value = "Return list of libraries",
      response = Object.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"admin", "datacollector:admin"})
   public Response getLibraries() {
      return Response.ok().type("application/json").entity(this.stageLibrary.getRepositoryManifestList()).build();
   }

   @GET
   @Path("/loadedStageLibraries")
   @ApiOperation(
      value = "Return list of loaded stage library id and label",
      response = Object.class,
      authorizations = {@Authorization("basic")},
      hidden = true
   )
   @Produces({"application/json"})
   @RolesAllowed({"admin", "datacollector:admin"})
   public Response getLoadedStageLibraries() {
      List stageLibraryInfoJsonList = (List)this.stageLibrary.getLoadedStageLibraries().stream().map((s) -> {
         return new StageLibraryInfoJson(s.getName(), s.getLabel(), s.getVersion());
      }).collect(Collectors.toList());
      return Response.ok().type("application/json").entity(stageLibraryInfoJsonList).build();
   }

   @POST
   @Path("/stageLibraries/install")
   @ApiOperation(
      value = "Install Stage libraries",
      response = Object.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"admin", "datacollector:admin"})
   public Response installLibraries(@QueryParam("withStageLibVersion") boolean withStageLibVersion, List libraryIdList) throws Exception {
      String runtimeDir = this.runtimeInfo.getRuntimeDir();
      String version = this.buildInfo.getVersion();
      Map libraryUrlList = StageLibraryUtil.getLibraryUrlList(this.stageLibrary.getRepositoryManifestList(), this.sdcVersion, withStageLibVersion, libraryIdList);
      StageLibraryUtil.installStageLibs(runtimeDir, version, libraryUrlList, (libId) -> {
         this.validateStageLibPresence(runtimeDir, libId);
      });
      return Response.ok().build();
   }

   private void validateStageLibPresence(String runtimeDir, String libraryId) throws Exception {
      Optional installedLibrary = this.stageLibrary.getLoadedStageLibraries().stream().filter((lib) -> {
         return libraryId.equals(lib.getName());
      }).findFirst();
      File libraryDirectory = new File(runtimeDir + "/streamsets-libs/" + libraryId);
      if (installedLibrary.isPresent() || libraryDirectory.exists()) {
         throw new RestException(RestErrors.REST_1002, new Object[]{libraryId, installedLibrary.isPresent() ? ((StageLibraryDefinition)installedLibrary.get()).getVersion() : "Unknown"});
      }
   }

   @POST
   @Path("/stageLibraries/uninstall")
   @ApiOperation(
      value = "Uninstall Stage libraries",
      response = Object.class,
      authorizations = {@Authorization("basic")}
   )
   @RolesAllowed({"admin", "datacollector:admin"})
   public Response uninstallLibraries(List libraryList) throws IOException, RestException {
      String runtimeDir = this.runtimeInfo.getRuntimeDir();
      Iterator var3 = libraryList.iterator();

      while(var3.hasNext()) {
         String libraryId = (String)var3.next();
         if (!libraryId.matches("[a-zA-Z0-9_-]+")) {
            throw new RestException(RestErrors.REST_1005, new Object[]{libraryId});
         }

         File libraryDirectory = new File(runtimeDir + "/streamsets-libs/" + libraryId);
         if (libraryDirectory.exists()) {
            FileUtils.deleteDirectory(libraryDirectory);
         }
      }

      return Response.ok().build();
   }

   @GET
   @Path("/stageLibraries/extras/list")
   @ApiOperation(
      value = "Return list of additional drivers",
      response = Object.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"admin", "datacollector:admin"})
   public Response getExtras(@QueryParam("libraryId") String libraryId) throws RestException {
      String libsExtraDir = this.runtimeInfo.getLibsExtraDir();
      if (StringUtils.isEmpty(libsExtraDir)) {
         throw new RestException(RestErrors.REST_1004, new Object[0]);
      } else {
         List extrasList = new ArrayList();
         List stageDefinitions = this.stageLibrary.getStages();
         Map installedLibrariesMap = new HashMap();
         Iterator var6 = stageDefinitions.iterator();

         while(true) {
            StageDefinition stageDefinition;
            do {
               do {
                  if (!var6.hasNext()) {
                     return Response.ok().type("application/json").entity(extrasList).build();
                  }

                  stageDefinition = (StageDefinition)var6.next();
               } while(installedLibrariesMap.containsKey(stageDefinition.getLibrary()));
            } while(!StringUtils.isEmpty(libraryId) && !stageDefinition.getLibrary().equals(libraryId));

            installedLibrariesMap.put(stageDefinition.getLibrary(), true);
            File stageLibExtraDir = new File(libsExtraDir, stageDefinition.getLibrary());
            if (stageLibExtraDir.exists()) {
               File extraJarsDir = new File(stageLibExtraDir, "lib");
               this.addExtras(extraJarsDir, stageDefinition.getLibrary(), extrasList, false);
               File extraEtc = new File(stageLibExtraDir, "etc");
               this.addExtras(extraEtc, stageDefinition.getLibrary(), extrasList, false);
            }
         }
      }
   }

   private void addExtras(File extraJarsDir, String libraryId, List extrasList, boolean nested) {
      if (extraJarsDir != null && extraJarsDir.exists()) {
         File[] files = extraJarsDir.listFiles();
         if (files != null) {
            File[] var6 = files;
            int var7 = files.length;

            for(int var8 = 0; var8 < var7; ++var8) {
               File f = var6[var8];
               if (f.isDirectory() && nested) {
                  this.addExtras(f, libraryId, extrasList, nested);
               } else if (!".empty".equals(f.getName())) {
                  extrasList.add(new StageLibraryExtrasJson(f.getAbsolutePath(), libraryId, f.getName()));
               }
            }
         }
      }

   }

   @POST
   @Path("/stageLibraries/extras/{library}/upload")
   @Consumes({"multipart/form-data"})
   @Produces({"text/plain"})
   @ApiOperation(
      value = "Install additional drivers",
      response = Object.class,
      authorizations = {@Authorization("basic")}
   )
   @RolesAllowed({"admin", "datacollector:admin"})
   public Response installExtras(@PathParam("library") String library, @FormDataParam("file") InputStream uploadedInputStream, @FormDataParam("file") FormDataContentDisposition fileDetail) throws IOException, RestException {
      String libsExtraDir = this.runtimeInfo.getLibsExtraDir();
      if (StringUtils.isEmpty(libsExtraDir)) {
         throw new RestException(RestErrors.REST_1004, new Object[0]);
      } else {
         File additionalLibraryFile = new File(libsExtraDir + "/" + library + "/" + "lib", fileDetail.getFileName());
         File parent = additionalLibraryFile.getParentFile();
         if (!parent.exists() && !parent.mkdirs()) {
            throw new RestException(RestErrors.REST_1003, new Object[]{parent.getName()});
         } else {
            this.saveFile(uploadedInputStream, additionalLibraryFile);
            return Response.ok().build();
         }
      }
   }

   private void saveFile(InputStream uploadedInputStream, File additionalLibraryFile) throws IOException {
      OutputStream outputStream = new FileOutputStream(additionalLibraryFile);

      try {
         IOUtils.copy(uploadedInputStream, outputStream);
      } catch (Throwable var7) {
         try {
            outputStream.close();
         } catch (Throwable var6) {
            var7.addSuppressed(var6);
         }

         throw var7;
      }

      outputStream.close();
   }

   @POST
   @Path("/stageLibraries/extras/delete")
   @ApiOperation(
      value = "Delete additional drivers",
      response = Object.class,
      authorizations = {@Authorization("basic")}
   )
   @RolesAllowed({"admin", "datacollector:admin"})
   public Response deleteExtras(List extrasList) throws IOException, RestException {
      String libsExtraDir = this.runtimeInfo.getLibsExtraDir();
      if (StringUtils.isEmpty(libsExtraDir)) {
         throw new RestException(RestErrors.REST_1004, new Object[0]);
      } else {
         Iterator var3 = extrasList.iterator();

         while(var3.hasNext()) {
            StageLibraryExtrasJson extrasJson = (StageLibraryExtrasJson)var3.next();
            File additionalLibraryFile = new File(libsExtraDir + "/" + extrasJson.getLibraryId() + "/" + "lib", extrasJson.getFileName());
            if (additionalLibraryFile.exists()) {
               FileUtils.forceDelete(additionalLibraryFile);
            }
         }

         return Response.ok().build();
      }
   }

   @GET
   @Path("/externalResources/download")
   @ApiOperation(
      value = "Download the external resources directory",
      response = Object.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/octet-stream"})
   @RolesAllowed({"admin", "datacollector:admin"})
   public Response downloadExternalLibraries() throws IOException, RestException {
      if (StringUtils.isEmpty(this.runtimeInfo.getLibsExtraDir())) {
         throw new RestException(RestErrors.REST_1004, new Object[0]);
      } else {
         File externalResourcesDir = new File(this.runtimeInfo.getExternalResourcesDir());
         String stagingDir = Files.createTempDirectory("externalResources").toFile().getAbsolutePath();
         File resourcesTarGz = new File(stagingDir, "externalResources.tar.gz");
         TarFileCreator.createTarGz(externalResourcesDir, resourcesTarGz);
         StreamingOutput streamingOutput = (output) -> {
            byte[] data = Files.readAllBytes(resourcesTarGz.toPath());
            output.write(data);
            output.flush();
         };
         return Response.ok(streamingOutput).header("Content-Disposition", "attachment; filename=\"externalResources.tar.gz\"").build();
      }
   }

   @GET
   @Path("/userStageLibraries/list")
   @ApiOperation(
      value = "Return list of user stage libraries information",
      response = Object.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"admin", "datacollector:admin"})
   public Response getUserStageLibrariesNames() {
      List extrasList = new ArrayList();
      if (this.runtimeInfo.getUserLibsDir() != null) {
         File userLibsDir = new File(this.runtimeInfo.getUserLibsDir());
         if (userLibsDir.exists()) {
            this.addExtras(userLibsDir, null, extrasList, false);
         }
      }

      return Response.ok().type("application/json").entity(extrasList).build();
   }

   @GET
   @Path("/resources/list")
   @ApiOperation(
      value = "Return list of resource files",
      response = Object.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @RolesAllowed({"admin", "datacollector:admin"})
   public Response getResourcesFileNames() {
      List extrasList = new ArrayList();
      File resourcesDir = new File(this.runtimeInfo.getResourcesDir());
      if (resourcesDir.exists()) {
         this.addExtras(resourcesDir, null, extrasList, true);
      }

      return Response.ok().type("application/json").entity(extrasList).build();
   }

   @POST
   @Path("/resources/upload")
   @Consumes({"multipart/form-data"})
   @ApiOperation(
      value = "Upload resources",
      response = Object.class,
      authorizations = {@Authorization("basic")}
   )
   @RolesAllowed({"admin", "datacollector:admin"})
   public Response uploadResourcesFile(@FormDataParam("file") InputStream uploadedInputStream, @FormDataParam("file") FormDataContentDisposition fileDetail) throws IOException, RestException {
      String resourcesDir = this.runtimeInfo.getResourcesDir();
      if (StringUtils.isEmpty(resourcesDir)) {
         throw new RestException(RestErrors.REST_1004, new Object[0]);
      } else {
         File resourceFile = new File(resourcesDir, fileDetail.getFileName());
         File parent = resourceFile.getParentFile();
         if (!parent.exists() && !parent.mkdirs()) {
            throw new RestException(RestErrors.REST_1003, new Object[]{parent.getName()});
         } else {
            this.saveFile(uploadedInputStream, resourceFile);
            return Response.ok().build();
         }
      }
   }

   @POST
   @Path("/resources/delete")
   @ApiOperation(
      value = "Delete resources file",
      response = Object.class,
      authorizations = {@Authorization("basic")}
   )
   @RolesAllowed({"admin", "datacollector:admin"})
   public Response deleteResourcesFile(List extrasList) throws IOException, RestException {
      String resourcesDir = this.runtimeInfo.getResourcesDir();
      if (StringUtils.isEmpty(resourcesDir)) {
         throw new RestException(RestErrors.REST_1004, new Object[0]);
      } else {
         Iterator var3 = extrasList.iterator();

         while(var3.hasNext()) {
            StageLibraryExtrasJson extrasJson = (StageLibraryExtrasJson)var3.next();
            File resourceFile = new File(resourcesDir, extrasJson.getFileName());
            if (resourceFile.exists()) {
               FileUtils.forceDelete(resourceFile);
            }
         }

         return Response.ok().build();
      }
   }

   @GET
   @Path("/stageLibraries/classpathHealth")
   @ApiOperation(
      value = "Validate health of classpath of all loaded stages.",
      response = Object.class,
      authorizations = {@Authorization("basic")}
   )
   @RolesAllowed({"admin", "datacollector:admin"})
   @Produces({"application/json"})
   public Response classpathHealth() {
      return Response.ok().entity(Collections.emptyList()).build();
   }

   @GET
   @Path("/definitions/connections")
   @ApiOperation(
      value = "Returns connection definitions",
      response = ConnectionsJson.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   public Response getConnections() {
      Collection<ConnectionDefinition> connectionDefs = this.stageLibrary.getConnections();
      List definitionsJson = (List)connectionDefs.stream().map((connection) -> {
         return new ConnectionDefinitionJson(connection, this.stageLibrary.getConnectionVerifiers(connection.getType()));
      }).collect(Collectors.toList());
      ConnectionsJson connectionDefinitions = new ConnectionsJson(definitionsJson);
      return Response.ok().type("application/json").entity(connectionDefinitions).build();
   }
}
