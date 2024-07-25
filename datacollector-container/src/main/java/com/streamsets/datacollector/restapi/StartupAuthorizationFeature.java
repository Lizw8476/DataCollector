package com.streamsets.datacollector.restapi;

import javax.ws.rs.container.DynamicFeature;
import javax.ws.rs.container.ResourceInfo;
import javax.ws.rs.core.FeatureContext;
import javax.ws.rs.ext.Provider;

@Provider
public class StartupAuthorizationFeature implements DynamicFeature {
   public void configure(ResourceInfo resourceInfo, FeatureContext context) {
      if (resourceInfo.getResourceClass().isAnnotationPresent(RequiresCredentialsDeployed.class)) {
         context.register(StartupAuthorizationFilter.class);
      }

   }
}
