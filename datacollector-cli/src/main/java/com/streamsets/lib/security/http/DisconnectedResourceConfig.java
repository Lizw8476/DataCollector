package com.streamsets.lib.security.http;

import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import org.glassfish.hk2.api.Factory;
import org.glassfish.hk2.utilities.binding.AbstractBinder;
import org.glassfish.jersey.server.ResourceConfig;

public class DisconnectedResourceConfig extends ResourceConfig {
   public DisconnectedResourceConfig() {
      this.register(new AbstractBinder() {
         protected void configure() {
            this.bindFactory(DisconnectedSSOServiceInjector.class).to(DisconnectedSSOService.class);
            this.bindFactory(AuthenticationResourceHandlerInjector.class).to(AuthenticationResourceHandler.class);
         }
      });
   }

   public static class AuthenticationResourceHandlerInjector implements Factory<AuthenticationResourceHandler> {
      private final AuthenticationResourceHandler handler;

      @Inject
      public AuthenticationResourceHandlerInjector(HttpServletRequest request) {
         this.handler = (AuthenticationResourceHandler)request.getServletContext().getAttribute("disconnected.sso.authentication.handler");
      }

      public AuthenticationResourceHandler provide() {
         return this.handler;
      }

      public void dispose(AuthenticationResourceHandler handler) {
      }
   }

   public static class DisconnectedSSOServiceInjector implements Factory<DisconnectedSSOService> {
      private final DisconnectedSSOService service;

      @Inject
      public DisconnectedSSOServiceInjector(HttpServletRequest request) {
         this.service = (DisconnectedSSOService)request.getServletContext().getAttribute("disconnected.sso.service");
      }

      public DisconnectedSSOService provide() {
         return this.service;
      }

      public void dispose(DisconnectedSSOService ssoService) {
      }
   }
}
