package com.streamsets.datacollector.restapi;

import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.datacollector.util.Configuration;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.Authorization;
import java.io.File;
import java.util.Date;
import java.util.Map;
import java.util.TimeZone;
import javax.annotation.security.DenyAll;
import javax.annotation.security.PermitAll;
import javax.inject.Inject;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Response;

@Path("/v1/system")
@Api("system")
@DenyAll
@RequiresCredentialsDeployed
public class ConfigurationResource {
   private static final String UI_PREFIX = "ui.";
   private final Configuration config;

   @Inject
   public ConfigurationResource(Configuration configuration) {
      this.config = configuration;
   }

   @GET
   @Path("/configuration/ui")
   @ApiOperation(
      value = "Returns UI SDC Configuration",
      response = Map.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   public Response getUIConfiguration() throws PipelineStoreException {
      Configuration configuration = this.config.getSubSetConfiguration("ui.");
      configuration.set("ui.debug", String.valueOf((new File("/.sdc.debug")).exists()));
      boolean inDaylight = TimeZone.getDefault().inDaylightTime(new Date());
      configuration.set("ui.server.timezone", TimeZone.getDefault().getDisplayName(inDaylight, 0));
      return Response.ok().type("application/json").entity(configuration).build();
   }

   @GET
   @Path("configuration")
   @ApiOperation(
      value = "Returns ALL SDC Configuration",
      response = Map.class,
      authorizations = {@Authorization("basic")}
   )
   @Produces({"application/json"})
   @PermitAll
   public Response getConfiguration() throws PipelineStoreException {
      return Response.ok().type("application/json").entity(this.config.maskSensitiveConfigs().getUnresolvedConfiguration()).build();
   }
}
