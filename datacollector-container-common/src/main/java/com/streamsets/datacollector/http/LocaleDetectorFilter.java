package com.streamsets.datacollector.http;

import com.streamsets.pipeline.api.impl.LocaleInContext;
import java.io.IOException;
import java.util.Locale;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;

public class LocaleDetectorFilter implements Filter {
   public void init(FilterConfig filterConfig) throws ServletException {
   }

   public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
      try {
         LocaleInContext.set(request.getLocale());
         chain.doFilter(request, response);
      } finally {
         LocaleInContext.set(null);
      }

   }

   public void destroy() {
   }
}
