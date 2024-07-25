package com.streamsets.datacollector.http;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Priority;
import javax.annotation.security.DenyAll;
import javax.annotation.security.PermitAll;
import javax.annotation.security.RolesAllowed;
import javax.ws.rs.ForbiddenException;
import javax.ws.rs.container.ContainerRequestContext;
import javax.ws.rs.container.ContainerRequestFilter;
import javax.ws.rs.container.DynamicFeature;
import javax.ws.rs.container.ResourceInfo;
import javax.ws.rs.core.FeatureContext;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.Status;
import org.glassfish.jersey.server.model.AnnotatedMethod;

public class RolesAnnotationFilter implements DynamicFeature {
   public static final String RESPONSE_ALLOWED_KEY = "allowed";

   public void configure(ResourceInfo resourceInfo, FeatureContext context) {
      AnnotatedMethod am = new AnnotatedMethod(resourceInfo.getResourceMethod());
      if (am.isAnnotationPresent(DenyAll.class)) {
         context.register(new RolesAllowedRequestFilter());
      } else {
         RolesAllowed ra = (RolesAllowed)am.getAnnotation(RolesAllowed.class);
         if (ra != null) {
            context.register(new RolesAllowedRequestFilter(ra.value()));
         } else if (!am.isAnnotationPresent(PermitAll.class)) {
            ra = (RolesAllowed)resourceInfo.getResourceClass().getAnnotation(RolesAllowed.class);
            if (ra != null) {
               context.register(new RolesAllowedRequestFilter(ra.value()));
            }

         }
      }
   }

   @Priority(2000)
   private static class RolesAllowedRequestFilter implements ContainerRequestFilter {
      private final boolean denyAll;
      private final String[] rolesAllowed;

      RolesAllowedRequestFilter() {
         this.denyAll = true;
         this.rolesAllowed = null;
      }

      RolesAllowedRequestFilter(String[] rolesAllowed) {
         this.denyAll = false;
         this.rolesAllowed = rolesAllowed != null ? rolesAllowed : new String[0];
      }

      public void filter(ContainerRequestContext requestContext) throws IOException {
         if (!this.denyAll) {
            if (this.rolesAllowed.length > 0 && !isAuthenticated(requestContext)) {
               throw this.createForbiddenException();
            }

            String[] var2 = this.rolesAllowed;
            int var3 = var2.length;

            for(int var4 = 0; var4 < var3; ++var4) {
               String role = var2[var4];
               if (requestContext.getSecurityContext().isUserInRole(role)) {
                  return;
               }
            }
         }

         throw this.createForbiddenException();
      }

      private static boolean isAuthenticated(ContainerRequestContext requestContext) {
         return requestContext.getSecurityContext().getUserPrincipal() != null;
      }

      private ForbiddenException createForbiddenException() {
         Map responseEntity = new LinkedHashMap();
         responseEntity.put("allowed", this.rolesAllowed);
         return new ForbiddenException(Response.status(Status.FORBIDDEN).type("application/json").entity(responseEntity).build());
      }
   }
}
