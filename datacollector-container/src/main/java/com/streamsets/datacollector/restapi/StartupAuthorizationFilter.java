package com.streamsets.datacollector.restapi;

import java.io.IOException;
import javax.ws.rs.container.ContainerRequestContext;
import javax.ws.rs.container.ContainerRequestFilter;
import javax.ws.rs.ext.Provider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Provider
public class StartupAuthorizationFilter implements ContainerRequestFilter {
   private static final Logger LOG = LoggerFactory.getLogger(StartupAuthorizationFilter.class);

   public void filter(ContainerRequestContext requestContext) throws IOException {
      if (!WebServerAgentCondition.canContinue()) {
         LOG.warn("Request for API received, but credentials have not been set yet");
         requestContext.abortWith(WebServerAgentCondition.fail());
      }

   }
}
