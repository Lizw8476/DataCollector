package com.streamsets.lib.security.http;

import java.io.IOException;
import java.net.URLEncoder;
import javax.servlet.ServletException;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class AbstractLoginServlet extends AbstractAuthHttpServlet {
   public static final String URL_PATH = "/security/login";
   private static final Logger LOG = LoggerFactory.getLogger(AbstractLoginServlet.class);

   protected abstract String getLoginPage();

   protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
      boolean toLoginPage = true;
      Cookie loginCookie = HttpUtils.getLoginCookie(req);
      if (loginCookie != null) {
         LOG.debug((String)"Request has a '{}' cookie", (Object)HttpUtils.getLoginCookieName());
         String tokenStr = loginCookie.getValue();
         if (tokenStr != null) {
            SSOPrincipal principal = null;

            try {
               principal = this.getSsoService().validateUserToken(tokenStr);
            } catch (Exception var9) {
               principal = null;
            }

            if (principal != null) {
               LOG.debug((String)"Request already has an authenticated user '{}', skipping login page", (Object)principal.getName());
               res.setHeader("X-SS-User-Auth-Token", tokenStr);
               String redirectUrl = req.getParameter("ss-requestedUrl");
               if (redirectUrl != null) {
                  boolean repeatedRedirect = req.getParameter("ss-repeated-redirect") != null;
                  if (repeatedRedirect) {
                     LOG.warn((String)"Request is a repeated redirect, invalidating token '{}'", (Object)tokenStr);
                     this.getSsoService().invalidateUserToken(tokenStr);
                  } else {
                     LOG.debug((String)"Redirecting back to '{}'", (Object)redirectUrl);
                     redirectUrl = this.createRedirectionUrl(redirectUrl, tokenStr);
                     res.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
                     res.setHeader("Pragma", "no-cache");
                     res.setHeader("Expires", "0");
                     res.sendRedirect(redirectUrl);
                     toLoginPage = false;
                  }
               } else {
                  res.setStatus(202);
                  toLoginPage = false;
               }
            } else {
               LOG.debug((String)"Request has an invalid '{}' cookie '{}'", (Object)HttpUtils.getLoginCookieName(), (Object)tokenStr);
            }
         }
      }

      if (toLoginPage) {
         this.dispatchToLoginPage(req, res);
      }

   }

   String createRedirectionUrl(String redirectUrl, String tokenStr) throws IOException {
      StringBuilder sb = new StringBuilder(redirectUrl);
      if (redirectUrl.contains("?")) {
         sb.append("&");
      } else {
         sb.append("?");
      }

      sb.append("ss-userAuthToken").append("=").append(URLEncoder.encode(tokenStr, "UTF-8")).append("&").append("ss-repeated-redirect").append("=");
      return sb.toString();
   }

   void dispatchToLoginPage(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
      StringBuilder sb = new StringBuilder(this.getLoginPage());
      String queryString = req.getQueryString();
      if (queryString != null) {
         sb.append("?").append(queryString);
      }

      this.getServletContext().getContext("/").getRequestDispatcher(sb.toString()).forward(req, res);
   }
}
