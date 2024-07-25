package com.streamsets.lib.security.http;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.IOException;
import java.io.Writer;
import java.util.Map;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.eclipse.jetty.http.HttpHeader;
import org.eclipse.jetty.security.Authenticator;
import org.eclipse.jetty.security.ServerAuthException;
import org.slf4j.Logger;

public abstract class AbstractSSOAuthenticator implements Authenticator {
   private static final String WWW_AUTHENTICATE = "WWW-Authenticate";
   private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
   private final SSOService ssoService;

   public AbstractSSOAuthenticator(SSOService ssoService) {
      this.ssoService = ssoService;
   }

   public SSOService getSsoService() {
      return this.ssoService;
   }

   protected abstract Logger getLog();

   public void setConfiguration(Authenticator.AuthConfiguration configuration) {
   }

   public String getAuthMethod() {
      return "SS-SSO";
   }

   public void prepareRequest(ServletRequest request) {
   }

   public boolean secureResponse(ServletRequest request, ServletResponse response, boolean mandatory, org.eclipse.jetty.server.Authentication.User validatedUser) throws ServerAuthException {
      return true;
   }

   String getRequestInfoForLogging(HttpServletRequest request, String principalId) {
      StringBuffer requestUrl = request.getRequestURL();
      if (request.getQueryString() != null) {
         requestUrl.append("?<QUERY_STRING>");
      }

      String method = request.getMethod();
      return " Principal: " + principalId + " " + method + " " + requestUrl;
   }

   public org.eclipse.jetty.server.Authentication returnUnauthorized(HttpServletRequest httpReq, HttpServletResponse httpRes, String principalId, String logMessageTemplate) throws ServerAuthException {
      return this.returnErrorResponse(httpReq, httpRes, 401, SSOError.SSO_01.toResponse(), principalId, logMessageTemplate);
   }

   public org.eclipse.jetty.server.Authentication returnErrorResponse(HttpServletRequest httpReq, HttpServletResponse httpRes, int httpCode, Map errorReason, String principalId, String logMessageTemplate) throws ServerAuthException {
      if (this.getLog().isDebugEnabled()) {
         this.getLog().debug((String)logMessageTemplate, (Object)this.getRequestInfoForLogging(httpReq, principalId));
      }

      try {
         httpRes.setHeader("WWW-Authenticate", "dpm");
         httpRes.setStatus(httpCode);
         httpRes.setContentType("application/json");
         OBJECT_MAPPER.writeValue((Writer)httpRes.getWriter(), errorReason);
         return org.eclipse.jetty.server.Authentication.SEND_FAILURE;
      } catch (IOException var8) {
         throw new ServerAuthException(Utils.format("Couldn't send error response: {}", var8.toString(), var8));
      }
   }

   protected org.eclipse.jetty.server.Authentication returnMoved(HttpServletRequest httpReq, HttpServletResponse httpRes, MovedException mex) {
      httpRes.setHeader(HttpHeader.LOCATION.asString(), mex.getNewUrl(httpReq));
      httpRes.setStatus(308);
      return org.eclipse.jetty.server.Authentication.SEND_FAILURE;
   }
}
