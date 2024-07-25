package com.streamsets.lib.security.http;

import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class AbstractLogoutServlet extends AbstractAuthHttpServlet {
   private static final Logger LOG = LoggerFactory.getLogger(AbstractLogoutServlet.class);
   public static final String URL_PATH = "/security/_logout";

   protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
      Cookie loginCookie = HttpUtils.getLoginCookie(req);
      if (loginCookie != null) {
         LOG.debug((String)"Request has a '{}' cookie", (Object)HttpUtils.getLoginCookieName());
         String tokenStr = loginCookie.getValue();
         this.getSsoService().invalidateUserToken(tokenStr);
      }

      if (req.getHeader("X-Requested-By") != null) {
         res.setStatus(200);
      } else {
         res.sendRedirect("/security/login");
      }

   }
}
