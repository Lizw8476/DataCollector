package com.streamsets.lib.security.http;

import com.streamsets.datacollector.util.Configuration;
import java.io.File;
import org.eclipse.jetty.servlet.ServletContextHandler;
import org.eclipse.jetty.servlet.ServletHolder;
import org.glassfish.jersey.servlet.ServletContainer;

public class DisconnectedSSOManager {
   public static final String SECURITY_RESOURCES = "/security/public-rest/*";
   public static final String DISCONNECTED_SSO_AUTHENTICATION_FILE = "disconnected-sso-credentials.json";
   public static final String DISCONNECTED_SSO_AUTHENTICATION_HANDLER_ATTR = "disconnected.sso.authentication.handler";
   public static final String DISCONNECTED_SSO_SERVICE_ATTR = "disconnected.sso.service";
   private final DisconnectedAuthentication authentication;
   private final DisconnectedSSOService ssoService;

   public DisconnectedSSOManager(String dataDir, Configuration configuration) {
      this.authentication = new DisconnectedAuthentication(new File(dataDir, "disconnected-sso-credentials.json"));
      this.ssoService = new DisconnectedSSOService(this.authentication);
      this.ssoService.setConfiguration(configuration);
   }

   public DisconnectedAuthentication getAuthentication() {
      return this.authentication;
   }

   public DisconnectedSSOService getSsoService() {
      return this.ssoService;
   }

   public void setEnabled(boolean enabled) {
      if (enabled && !this.ssoService.isEnabled()) {
         this.authentication.reset();
      }

      this.ssoService.setEnabled(enabled);
   }

   public boolean isEnabled() {
      return this.ssoService.isEnabled();
   }

   public void registerResources(ServletContextHandler handler) {
      ServletHolder jerseyServlet = new ServletHolder(ServletContainer.class);
      jerseyServlet.setInitParameter("jersey.config.server.provider.packages", this.getClass().getPackage().getName());
      jerseyServlet.setInitParameter("javax.ws.rs.Application", DisconnectedResourceConfig.class.getName());
      handler.addServlet(jerseyServlet, "/security/public-rest/*");
      AuthenticationResourceHandler authenticationResourceHandler = new AuthenticationResourceHandler(this.getAuthentication(), false);
      handler.setAttribute("disconnected.sso.authentication.handler", authenticationResourceHandler);
      handler.setAttribute("disconnected.sso.service", this.getSsoService());
      ServletHolder login = new ServletHolder(new DisconnectedLoginServlet(this.getSsoService()));
      handler.addServlet(login, "/security/login");
      ServletHolder logout = new ServletHolder(new DisconnectedLogoutServlet(this.getSsoService()));
      handler.addServlet(logout, "/security/_logout");
   }
}
