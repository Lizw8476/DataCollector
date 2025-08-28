package com.streamsets.datacollector.restapi;

import com.google.common.collect.ImmutableSet;
import com.streamsets.datacollector.activation.Activation;
import com.streamsets.datacollector.usagestats.StatsCollector;
import com.streamsets.datacollector.util.PipelineException;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.Authorization;
import java.io.IOException;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import javax.annotation.security.DenyAll;
import javax.annotation.security.PermitAll;
import javax.annotation.security.RolesAllowed;
import javax.inject.Inject;
import javax.ws.rs.Consumes;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.Status;

@Path("/v1/activation")
@Api("activation")
@DenyAll
@RequiresCredentialsDeployed
public class ActivationResource {
   static final String LICENSE_TYPE = "licenseType";
   static final Set AUTO_OPT_IN_TYPES = ImmutableSet.of("TRIAL", "REGISTRATION");
   private final Activation activation;
   private final StatsCollector statsCollector;

   @Inject
   public ActivationResource(Activation activation, StatsCollector statsCollector) {
      this.activation = activation;
      this.statsCollector = statsCollector;
   }

   @GET
   @ApiOperation(
      value = "Returns SDC activation information",
      response = Map.class,
      authorizations = {@Authorization("guest")}
   )
   @Produces({"application/json"})
   @PermitAll
   public Response getActivation() throws PipelineException, IOException {
      return Response.status(Status.OK).entity(this.activation).build();
   }

   @POST
   @ApiOperation(
      value = "Uploads the SDC activation key",
      response = Map.class,
      authorizations = {@Authorization("admin")}
   )
   @Consumes({"text/plain"})
   @Produces({"application/json"})
   //@RolesAllowed({"admin", "datacollector:admin", "admin-activation"})
   @PermitAll
   public Response updateActivation(String activationKey) throws PipelineException, IOException {
      if (!this.activation.isEnabled()) {
         return Response.status(Status.NOT_IMPLEMENTED).build();
      } else {
         this.activation.setActivationKey(activationKey);
         Map additionalInfo = (Map)Optional.ofNullable(this.activation.getInfo()).map(Activation.Info::getAdditionalInfo).orElse(Collections.emptyMap());
         Object licenseType = additionalInfo.get("licenseType");
         boolean canOptIn = licenseType == null || AUTO_OPT_IN_TYPES.contains(licenseType);
         if (!this.statsCollector.isOpted() && canOptIn) {
            this.statsCollector.setTelemetryActive(true);
         }

         return Response.status(Status.OK).entity(this.activation).build();
      }
   }
}
