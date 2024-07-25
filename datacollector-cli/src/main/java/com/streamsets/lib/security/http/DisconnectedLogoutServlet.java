package com.streamsets.lib.security.http;

import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public class DisconnectedLogoutServlet extends AbstractLogoutServlet {
   private final DisconnectedSSOService service;

   public DisconnectedLogoutServlet(DisconnectedSSOService service) {
      this.service = service;
   }

   protected SSOService getSsoService() {
      return this.service;
   }

   protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
      if (this.service.isEnabled()) {
         super.service(req, resp);
      } else {
         resp.sendError(503);
      }

   }
}
