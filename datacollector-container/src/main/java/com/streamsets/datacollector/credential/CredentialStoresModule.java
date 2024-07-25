package com.streamsets.datacollector.credential;

import dagger.Module;
import dagger.Provides;
import javax.inject.Singleton;

@Module(
   injects = {CredentialStoresTask.class},
   library = true,
   complete = false
)
public class CredentialStoresModule {
   @Provides
   @Singleton
   public CredentialStoresTask provideCredentialStores(CredentialStoresTaskImpl credentialStoresTask) {
      return credentialStoresTask;
   }
}
