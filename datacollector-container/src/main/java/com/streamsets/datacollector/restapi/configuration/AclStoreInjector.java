package com.streamsets.datacollector.restapi.configuration;

import com.streamsets.datacollector.store.AclStoreTask;
import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import org.glassfish.hk2.api.Factory;

public class AclStoreInjector implements Factory<AclStoreTask> {
   public static final String ACL_STORE = "acl-store";
   private AclStoreTask aclStore;

   @Inject
   public AclStoreInjector(HttpServletRequest request) {
      this.aclStore = (AclStoreTask)request.getServletContext().getAttribute("acl-store");
   }

   public AclStoreTask provide() {
      return this.aclStore;
   }

   public void dispose(AclStoreTask pipelineStore) {
   }
}
