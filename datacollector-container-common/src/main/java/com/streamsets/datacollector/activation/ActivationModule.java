package com.streamsets.datacollector.activation;

import com.streamsets.datacollector.main.RuntimeInfo;
import dagger.Module;
import dagger.Provides;
import javax.inject.Singleton;

@Module(
   injects = {Activation.class},
   library = true,
   complete = false
)
public class ActivationModule {
   @Provides
   @Singleton
   public Activation provideActivation(RuntimeInfo runtimeInfo) {
      return (new ActivationLoader(runtimeInfo)).getActivation();
   }
}
