package com.streamsets.datacollector.publicrestapi;

import com.google.common.collect.ImmutableMap;
import com.streamsets.datacollector.event.binding.MessagingDtoJsonMapper;
import com.streamsets.datacollector.execution.Manager;
import com.streamsets.datacollector.execution.PipelineState;
import com.streamsets.datacollector.execution.Previewer;
import com.streamsets.datacollector.execution.Runner;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.restapi.bean.CallbackInfoJson;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.lib.security.http.DisconnectedSecurityInfo;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.File;
import java.io.IOException;
import java.util.Map;
import javax.annotation.security.DenyAll;
import javax.annotation.security.PermitAll;
import javax.inject.Inject;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Path("/v1/cluster")
@DenyAll
public class PublicClusterResource {
   private static final Logger LOG = LoggerFactory.getLogger(PublicClusterResource.class);
   private final Manager manager;
   private final RuntimeInfo runtimeInfo;

   @Inject
   public PublicClusterResource(Manager pipelineStateManager, RuntimeInfo runtimeInfo) {
      this.manager = pipelineStateManager;
      this.runtimeInfo = runtimeInfo;
   }

   Map updateSlaveCallbackInfo(CallbackInfoJson callbackInfoJson) throws PipelineException {
      Runner runner = this.manager.getRunner(callbackInfoJson.getName(), callbackInfoJson.getRev());
      PipelineState pipelineState = runner.getState();
      if (!pipelineState.getStatus().isActive()) {
         if ("sdc".equals(this.runtimeInfo.getProductName())) {
            throw new RuntimeException(Utils.format("Pipeline '{}::{}' is not active, but is '{}'", new Object[]{callbackInfoJson.getName(), callbackInfoJson.getRev(), runner.getState().getStatus()}));
         } else {
            LOG.warn("Driver Callback: Pipeline '{}' is not active, but is '{}', sending terminate message to the driver", callbackInfoJson.getName(), runner.getState().getStatus());
            return ImmutableMap.of("terminate", true, "status", pipelineState.getStatus(), "message", pipelineState.getMessage() != null ? pipelineState.getMessage() : "");
         }
      } else {
         return runner.updateSlaveCallbackInfo(callbackInfoJson.getCallbackInfo());
      }
   }

   /** @deprecated */
   @Deprecated
   @POST
   @Path("/callback")
   @PermitAll
   public Response callback(CallbackInfoJson callbackInfoJson) throws PipelineException {
      this.updateSlaveCallbackInfo(callbackInfoJson);
      return Response.ok().build();
   }

   @POST
   @Path("/callbackWithResponse")
   @Produces({"application/json"})
   @PermitAll
   public Response callbackWithResponse(CallbackInfoJson callbackInfoJson) throws PipelineException, IOException {
      Map response = this.updateSlaveCallbackInfo(callbackInfoJson);
      if (this.runtimeInfo.isDPMEnabled() && "dc".equalsIgnoreCase(this.runtimeInfo.getComponentType())) {
         File storeFile = new File(this.runtimeInfo.getDataDir(), "disconnected-sso-credentials.json");
         DisconnectedSecurityInfo disconnectedSecurityInfo = DisconnectedSecurityInfo.fromJsonFile(storeFile);
         return Response.ok().type("application/json").entity(MessagingDtoJsonMapper.INSTANCE.toJson(disconnectedSecurityInfo)).build();
      } else {
         return Response.ok(response).build();
      }
   }

   @POST
   @Path("/previewCallback/{previewerId}")
   @Produces({"application/json"})
   @PermitAll
   public Response previewCallback(@PathParam("previewerId") String previewerId, CallbackInfoJson callbackInfoJson) {
      Previewer previewer = this.manager.getPreviewer(previewerId);
      if (previewer != null) {
         Map response = previewer.updateCallbackInfo(callbackInfoJson.getCallbackInfo());
         return Response.ok(response).build();
      } else {
         throw new RuntimeException(Utils.format("Pipeline '{}' previewer '{} is not available", new Object[]{callbackInfoJson.getName(), previewerId}));
      }
   }
}
