package com.streamsets.datacollector.restapi.rbean.rest;

import java.io.IOException;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;

public class RestResourceContextFilter implements Filter {
   private static final ThreadLocal<Boolean> REST_RESOURCE_TL = ThreadLocal.withInitial(() -> {
      return Boolean.FALSE;
   });

   public void init(FilterConfig filterConfig) throws ServletException {
   }

   public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain filterChain) throws IOException, ServletException {
      try {
         REST_RESOURCE_TL.remove();
         filterChain.doFilter(servletRequest, servletResponse);
      } finally {
         REST_RESOURCE_TL.remove();
      }

   }

   public void destroy() {
   }

   static void setRestResource() {
      REST_RESOURCE_TL.set(Boolean.TRUE);
   }

   static boolean isRestResource() {
      return (Boolean)REST_RESOURCE_TL.get();
   }
}
