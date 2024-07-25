package com.streamsets.datacollector.restapi;

import com.google.common.base.Joiner;
import com.streamsets.datacollector.callback.CallbackInfo;
import com.streamsets.datacollector.callback.CallbackObjectType;
import com.streamsets.datacollector.execution.Manager;
import com.streamsets.datacollector.execution.Runner;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.PipelineException;
import java.io.IOException;
import java.security.Principal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import javax.annotation.security.DenyAll;
import javax.annotation.security.PermitAll;
import javax.inject.Inject;
import javax.servlet.http.HttpServletResponse;
import javax.ws.rs.DefaultValue;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.SecurityContext;

@Path("/v1/cluster")
@DenyAll
@RequiresCredentialsDeployed
public class ClusterResource {
   private final Manager manager;
   private final String user;
   private final Configuration configuration;

   @Inject
   public ClusterResource(Manager pipelineStateManager, Principal user, Configuration configuration) {
      this.manager = pipelineStateManager;
      this.user = user.getName();
      this.configuration = configuration;
   }

   @GET
   @Path("/redirectToSlave")
   @PermitAll
   public Response redirectToSlaveInstance(@QueryParam("name") String name, @QueryParam("rev") @DefaultValue("0") String rev, @QueryParam("sdcURL") String sdcURL, @Context HttpServletResponse response, @Context SecurityContext context) throws IOException, PipelineException {
      Runner runner = this.manager.getRunner(name, rev);
      Collection callbackInfoCollection = runner.getSlaveCallbackList(CallbackObjectType.METRICS);
      CallbackInfo slaveCallbackInfo = null;
      Iterator var9 = callbackInfoCollection.iterator();

      while(var9.hasNext()) {
         CallbackInfo callbackInfo = (CallbackInfo)var9.next();
         if (sdcURL.equals(callbackInfo.getSdcURL())) {
            slaveCallbackInfo = callbackInfo;
         }
      }

      if (slaveCallbackInfo == null) {
         throw new RuntimeException("No Slave Instance found with URL - " + sdcURL);
      } else {
         List authTokens = new ArrayList();
         Principal principal = context.getUserPrincipal();
         String user;
         if (principal != null) {
            user = principal.getName();
            if (context.isUserInRole("guest") || context.isUserInRole("datacollector:guest")) {
               authTokens.add(slaveCallbackInfo.getGuestToken());
            }

            if (context.isUserInRole("manager") || context.isUserInRole("datacollector:manager")) {
               authTokens.add(slaveCallbackInfo.getManagerToken());
            }

            if (context.isUserInRole("creator") || context.isUserInRole("datacollector:creator")) {
               authTokens.add(slaveCallbackInfo.getCreatorToken());
            }

            if (context.isUserInRole("admin") || context.isUserInRole("datacollector:admin")) {
               authTokens.add(slaveCallbackInfo.getAdminToken());
            }
         } else {
            user = "admin";
            authTokens.add(slaveCallbackInfo.getAdminToken());
         }

         Joiner joiner = Joiner.on(",").skipNulls();
         String slaveURL = slaveCallbackInfo.getSdcURL() + "/collector/pipeline/" + name + "?auth_user=" + user + "&auth_token=" + joiner.join(authTokens);
         response.sendRedirect(slaveURL);
         return Response.ok().build();
      }
   }
}
