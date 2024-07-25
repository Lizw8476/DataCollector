package com.streamsets.lib.security.http;

import javax.servlet.http.HttpServletRequest;

public class MovedException extends RuntimeException {
   private final String url;

   public MovedException(String url) {
      super("Location: " + url);
      this.url = url;
   }

   public String getUrl() {
      return this.url;
   }

   public String getBaseUrl() {
      return extractBaseUrl(this.url);
   }

   public String getNewUrl(HttpServletRequest req) {
      StringBuilder sb = (new StringBuilder(this.getBaseUrl())).append(req.getRequestURI());
      if (req.getQueryString() != null) {
         sb.append("?").append(req.getQueryString());
      }

      return sb.toString();
   }

   public static String extractBaseUrl(String url) {
      String baseUrl = null;
      int hostStart = url.indexOf("//");
      if (hostStart > -1) {
         hostStart += 2;
         int pathStart = url.indexOf("/", hostStart);
         if (pathStart == -1) {
            baseUrl = url;
         } else {
            baseUrl = url.substring(0, pathStart);
         }
      }

      return baseUrl;
   }
}
