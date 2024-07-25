package com.streamsets.datacollector.restapi;

import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.restapi.bean.BeanHelper;
import com.streamsets.datacollector.restapi.bean.PipelineConfigurationJson;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.validation.PipelineConfigurationValidator;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import java.security.Principal;
import java.util.HashMap;
import javax.inject.Inject;
import javax.ws.rs.Consumes;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Response;

@Path("/v1")
@Api("upgrader")
public class PipelineUpgraderResource {
   private final StageLibraryTask stageLibrary;
   private final BuildInfo buildInfo;
   private final String user;

   @Inject
   public PipelineUpgraderResource(StageLibraryTask stageLibrary, BuildInfo buildInfo, Configuration configuration, RuntimeInfo runtimeInfo, Principal principal) {
      this.stageLibrary = stageLibrary;
      this.buildInfo = buildInfo;
      this.user = principal.getName();
      PipelineBeanCreator.prepareForConnections(configuration, runtimeInfo);
   }

   @Path("/pipeline-upgrader")
   @POST
   @ApiOperation(
      value = "Upgrades a pipeline for the current SDC",
      response = PipelineConfigurationJson.class
   )
   @Consumes({"application/json"})
   @Produces({"application/json"})
   public Response upgrade(@ApiParam(name = "pipeline",required = true) PipelineConfigurationJson pipeline) {
      PipelineConfiguration pipelineConfig = BeanHelper.unwrapPipelineConfiguration(pipeline);
      String name = pipelineConfig.getTitle();
      PipelineConfigurationValidator validator = (new PipelineConfigurationValidator.Builder()).setStageLibraryTask(this.stageLibrary).setBuildInfo(this.buildInfo).setName(name).setPipelineConfiguration(pipelineConfig).setUser(this.user).setConnections(new HashMap()).build();
      pipelineConfig = validator.validate();
      return Response.ok().entity(BeanHelper.wrapPipelineConfiguration(pipelineConfig)).build();
   }
}
