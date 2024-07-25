package com.streamsets.pipeline.http;

import com.streamsets.datacollector.masking.PIIMasker;
import java.io.IOException;
import java.security.Principal;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import org.slf4j.MDC;

public class MDCFilter implements Filter {
   public void init(FilterConfig filterConfig) throws ServletException {
   }

   public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
      try {
         Principal principal = ((HttpServletRequest)request).getUserPrincipal();
         if (principal != null) {
            MDC.put("s-user", PIIMasker.maskIfNeededByHash(principal.getName()));
         } else {
            MDC.put("s-user", "?");
         }

         chain.doFilter(request, response);
      } finally {
         MDC.clear();
      }

   }

   public void destroy() {
   }
}
