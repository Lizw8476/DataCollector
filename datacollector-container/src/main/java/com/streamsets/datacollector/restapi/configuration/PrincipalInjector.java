package com.streamsets.datacollector.restapi.configuration;

import java.security.Principal;
import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import org.glassfish.hk2.api.Factory;

public class PrincipalInjector implements Factory<Principal> {
   private Principal principal;

   @Inject
   public PrincipalInjector(HttpServletRequest request) {
      this.principal = request.getUserPrincipal();
      if (this.principal == null) {
         this.principal = new Principal() {
            public String getName() {
               return "anonymous";
            }
         };
      }

   }

   public Principal provide() {
      return this.principal;
   }

   public void dispose(Principal principal) {
   }
}
