package com.streamsets.datacollector.http;

import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.util.Configuration;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import org.eclipse.jetty.http.HttpHeader;
import org.eclipse.jetty.security.Authenticator;
import org.eclipse.jetty.security.LoginService;
import org.eclipse.jetty.security.ServerAuthException;
import org.eclipse.jetty.security.authentication.FormAuthenticator;
import org.eclipse.jetty.security.authentication.LoginAuthenticator;
import org.eclipse.jetty.security.authentication.SessionAuthentication;
import org.eclipse.jetty.server.Authentication;
import org.eclipse.jetty.server.UserIdentity;
import org.eclipse.jetty.util.B64Code;

public class ProxyAuthenticator extends LoginAuthenticator {
   private final RuntimeInfo runtimeInfo;
   private final LoginAuthenticator authenticator;
   private final Configuration conf;
   public static final String AUTH_TOKEN = "auth_token";
   public static final String AUTH_USER = "auth_user";
   private static final String TOKEN_AUTHENTICATION_USER_NAME = "admin";

   public ProxyAuthenticator(LoginAuthenticator authenticator, RuntimeInfo runtimeInfo, Configuration conf) {
      this.authenticator = authenticator;
      this.runtimeInfo = runtimeInfo;
      this.conf = conf;
   }

   public void prepareRequest(ServletRequest request) {
      super.prepareRequest(request);
      this.authenticator.prepareRequest(request);
   }

   public UserIdentity login(String username, Object password, ServletRequest request) {
      return this.authenticator.login(username, password, request);
   }

   public void setConfiguration(Authenticator.AuthConfiguration configuration) {
      super.setConfiguration(configuration);
      this.authenticator.setConfiguration(configuration);
   }

   public LoginService getLoginService() {
      return this.authenticator.getLoginService();
   }

   protected HttpSession renewSession(HttpServletRequest request, HttpServletResponse response) {
      return super.renewSession(request, response);
   }

   public String getAuthMethod() {
      return this.authenticator.getAuthMethod();
   }

   public boolean secureResponse(ServletRequest request, ServletResponse response, boolean mandatory, Authentication.User validatedUser) throws ServerAuthException {
      return this.authenticator.secureResponse(request, response, mandatory, validatedUser);
   }

   public Authentication validateRequest(ServletRequest req, ServletResponse res, boolean mandatory) throws ServerAuthException {
      HttpServletRequest request = (HttpServletRequest)req;
      HttpServletResponse response = (HttpServletResponse)res;
      HttpSession session = request.getSession(true);
      Authentication authentication = (Authentication)session.getAttribute("org.eclipse.jetty.security.UserIdentity");
      if ("OPTIONS".equals(request.getMethod())) {
         response.setHeader("Access-Control-Allow-Origin", this.conf.get("http.access.control.allow.origin", "*"));
         response.setHeader("Access-Control-Allow-Headers", this.conf.get("http.access.control.allow.headers", "origin, content-type, cache-control, accept, authorization, x-requested-by, x-ss-user-auth-token, x-ss-rest-call"));
         response.setHeader("Access-Control-Allow-Methods", this.conf.get("http.access.control.allow.methods", "GET, POST, PUT, DELETE, OPTIONS, HEAD"));
         return Authentication.SEND_SUCCESS;
      } else {
         if (authentication == null) {
            String authToken = request.getHeader("auth_token");
            String authUser = request.getHeader("auth_user");
            if (authToken == null) {
               authToken = request.getParameter("auth_token");
               authUser = request.getParameter("auth_user");
               if (authUser == null) {
                  authUser = "admin";
               }
            }

            if (authToken != null && this.runtimeInfo.isValidAuthenticationToken(authToken)) {
               SdcHashLoginService loginService = (SdcHashLoginService)this.getLoginService();
               UserIdentity userIdentity = loginService.getUserIdentity(authUser);
               Authentication cached = new SessionAuthentication(this.getAuthMethod(), userIdentity, null);
               session.setAttribute("org.eclipse.jetty.security.UserIdentity", cached);
            }

            if (this.authenticator instanceof FormAuthenticator) {
               String credentials = request.getHeader(HttpHeader.AUTHORIZATION.asString());
               String basePath;
               if (credentials != null) {
                  int space = credentials.indexOf(32);
                  if (space > 0) {
                     basePath = credentials.substring(0, space);
                     if ("basic".equalsIgnoreCase(basePath)) {
                        credentials = credentials.substring(space + 1);
                        credentials = B64Code.decode(credentials, StandardCharsets.ISO_8859_1);
                        int i = credentials.indexOf(58);
                        if (i > 0) {
                           String username = credentials.substring(0, i);
                           String password = credentials.substring(i + 1);
                           UserIdentity userIdentity = this.login(username, password, request);
                           if (userIdentity == null) {
                              try {
                                 response.setHeader(HttpHeader.WWW_AUTHENTICATE.asString(), "basic realm=\"" + this._loginService.getName() + '"');
                                 response.sendError(401);
                                 return Authentication.SEND_CONTINUE;
                              } catch (IOException var18) {
                                 throw new ServerAuthException(var18);
                              }
                           }

                           if (session.getAttribute("org.eclipse.jetty.security.UserIdentity") == null) {
                              Authentication cached = new SessionAuthentication(this.getAuthMethod(), userIdentity, null);
                              session.setAttribute("org.eclipse.jetty.security.UserIdentity", cached);
                           }
                        }
                     }
                  }
               } else {
                  String pathInfo = request.getPathInfo();
                  if ("/j_security_check".equals(pathInfo)) {
                     basePath = request.getParameter("basePath");
                     if (basePath == null || basePath.trim().length() == 0) {
                        basePath = "/";
                     }

                     String redirectURL = (String)session.getAttribute("org.eclipse.jetty.security.form_URI");
                     if (redirectURL != null && (redirectURL.contains("rest/v1/") || redirectURL.contains("jmx")) || !basePath.equals("/")) {
                        session.setAttribute("org.eclipse.jetty.security.form_URI", basePath);
                     }
                  }
               }
            }
         }

         return this.authenticator.validateRequest(req, res, mandatory);
      }
   }
}
