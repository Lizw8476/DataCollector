package com.streamsets.datacollector.publicrestapi;

import com.streamsets.datacollector.execution.Manager;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.restapi.GatewayBaseResource;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.pipeline.api.gateway.GatewayInfo;
import com.streamsets.pipeline.api.impl.Utils;
import javax.annotation.security.PermitAll;
import javax.inject.Inject;
import javax.ws.rs.Path;

@Path("/v1/gateway")
@PermitAll
public class PublicGatewayResource extends GatewayBaseResource {
   @Inject
   public PublicGatewayResource(Manager manager, PipelineStoreTask store, RuntimeInfo runtimeInfo) {
      this.runtimeInfo = runtimeInfo;
      this.store = store;
      this.manager = manager;
   }

   protected void validateRequest(GatewayInfo gatewayInfo) throws PipelineException {
      Utils.checkState(!gatewayInfo.getNeedGatewayAuth(), Utils.format("Invalid request", new Object[0]));
      super.validateRequest(gatewayInfo);
   }

   protected String getBaseUrlPath() {
      return "public-rest/";
   }
}
