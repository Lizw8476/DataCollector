package com.streamsets.datacollector.http;

import java.io.IOException;
import java.security.Principal;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletRequestWrapper;
import org.eclipse.jetty.security.AbstractLoginService;
import org.eclipse.jetty.util.security.Password;

public class AlwaysAllRolesFilter implements Filter {
   public void init(FilterConfig filterConfig) throws ServletException {
   }

   public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
      request = new HttpServletRequestWrapper((HttpServletRequest)request) {
         public boolean isUserInRole(String role) {
            return true;
         }

         public Principal getUserPrincipal() {
            return new AbstractLoginService.UserPrincipal("admin", new Password("admin"));
         }
      };
      chain.doFilter(request, response);
   }

   public void destroy() {
   }
}
