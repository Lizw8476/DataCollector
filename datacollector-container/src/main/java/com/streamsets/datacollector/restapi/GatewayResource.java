package com.streamsets.datacollector.restapi;

import com.streamsets.datacollector.execution.AclManager;
import com.streamsets.datacollector.execution.Manager;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.main.UserGroupManager;
import com.streamsets.datacollector.restapi.bean.UserJson;
import com.streamsets.datacollector.store.AclStoreTask;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.store.impl.AclPipelineStoreTask;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.lib.security.http.SSOPrincipal;
import com.streamsets.pipeline.api.gateway.GatewayInfo;
import com.streamsets.pipeline.api.impl.Utils;
import java.security.Principal;
import javax.annotation.security.RolesAllowed;
import javax.inject.Inject;
import javax.ws.rs.Path;

@Path("/v1/gateway")
@RolesAllowed({"manager", "admin", "datacollector:manager", "datacollector:admin"})
public class GatewayResource extends GatewayBaseResource {
   @Inject
   public GatewayResource(Manager manager, Principal principal, PipelineStoreTask store, AclStoreTask aclStore, RuntimeInfo runtimeInfo, UserGroupManager userGroupManager) {
      this.runtimeInfo = runtimeInfo;
      UserJson currentUser;
      if (runtimeInfo.isDPMEnabled() && !runtimeInfo.isRemoteSsoDisabled()) {
         currentUser = new UserJson((SSOPrincipal)principal);
      } else {
         currentUser = userGroupManager.getUser(principal);
      }

      if (runtimeInfo.isAclEnabled()) {
         this.store = new AclPipelineStoreTask(store, aclStore, currentUser);
         this.manager = new AclManager(manager, aclStore, currentUser);
      } else {
         this.store = store;
         this.manager = manager;
      }

   }

   protected void validateRequest(GatewayInfo gatewayInfo) throws PipelineException {
      Utils.checkState(gatewayInfo.getNeedGatewayAuth(), Utils.format("Invalid request", new Object[0]));
      super.validateRequest(gatewayInfo);
   }

   protected String getBaseUrlPath() {
      return "rest/";
   }
}
