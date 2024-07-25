package com.streamsets.datacollector.activation;

import dagger.Module;
import dagger.ObjectGraph;
import dagger.Provides;
import javax.inject.Singleton;

@Module(
   injects = {Activation.class}
)
public class ActivationOverrideModule {
   private final ObjectGraph graph;

   public ActivationOverrideModule(ObjectGraph graph) {
      this.graph = graph;
   }

   @Provides
   @Singleton
   public Activation provideActivation() {
      return (Activation)this.graph.get(Activation.class);
   }
}
