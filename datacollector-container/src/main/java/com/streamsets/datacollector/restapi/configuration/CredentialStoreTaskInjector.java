package com.streamsets.datacollector.restapi.configuration;

import com.streamsets.datacollector.credential.CredentialStoresTask;
import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import org.glassfish.hk2.api.Factory;

public class CredentialStoreTaskInjector implements Factory<CredentialStoresTask> {
   public static final String CREDENTIAL_STORE_TASK = "credential-store-task";
   private CredentialStoresTask credentialStoreTask;

   @Inject
   public CredentialStoreTaskInjector(HttpServletRequest request) {
      this.credentialStoreTask = (CredentialStoresTask)request.getServletContext().getAttribute("credential-store-task");
   }

   public CredentialStoresTask provide() {
      return this.credentialStoreTask;
   }

   public void dispose(CredentialStoresTask task) {
   }
}
