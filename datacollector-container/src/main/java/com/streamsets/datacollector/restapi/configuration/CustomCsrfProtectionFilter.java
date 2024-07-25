package com.streamsets.datacollector.restapi.configuration;

import com.google.common.collect.ImmutableSet;
import java.io.IOException;
import java.util.Set;
import javax.ws.rs.container.ContainerRequestContext;
import org.glassfish.jersey.server.filter.CsrfProtectionFilter;

public class CustomCsrfProtectionFilter extends CsrfProtectionFilter {
   private static final Set EXCEPTIONS = ImmutableSet.of("/rest/v1/aregistration");
   private static final String POST = "POST";

   public void filter(ContainerRequestContext rc) throws IOException {
      if (!"POST".equals(rc.getMethod()) || !EXCEPTIONS.contains(rc.getUriInfo().getAbsolutePath().getPath())) {
         super.filter(rc);
      }

   }
}
