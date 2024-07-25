package com.streamsets.datacollector.credential;

import com.streamsets.datacollector.task.Task;
import com.streamsets.pipeline.api.credential.CredentialStore;
import com.streamsets.pipeline.api.credential.ManagedCredentialStore;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Collections;
import java.util.List;

public interface CredentialStoresTask extends Task {
   String MANAGED_DEFAULT_CREDENTIAL_STORE_CONFIG = "auto.managed.default.credentialStores";
   String SSH_PUBLIC_KEY_SECRET = "sdc/defaultPublicKey";
   String DEFAULT_SDC_GROUP = "all";
   List DEFAULT_SDC_GROUP_AS_LIST = Collections.singletonList("all");
   String PIPELINE_CREDENTIAL_PREFIX = "PIPELINE_VAULT_";

   List getConfiguredStoreDefinititions();

   ManagedCredentialStore getDefaultManagedCredentialStore();

   static void checkManagedState(CredentialStore credentialStore) {
      Utils.checkState(ManagedCredentialStore.class.isAssignableFrom(credentialStore.getClass()), "Not a managed credential store");
   }
}
