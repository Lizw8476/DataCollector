package com.streamsets.lib.security.http;

import com.google.common.base.Splitter;
import com.google.common.base.Strings;
import java.util.List;
import javax.servlet.ServletRequest;
import javax.servlet.http.HttpServletRequest;

public class SSOPrincipalUtils {
   private static final Splitter xffSplitter = Splitter.on(",").omitEmptyStrings().trimResults();
   static final String CLIENT_IP_HEADER = "X-Forwarded-For";
   static final String UNKNOWN_IP = "unknown";

   public static String getClientIpAddress(HttpServletRequest request) {
      String xff = request.getHeader("X-Forwarded-For");
      List ipList = xffSplitter.splitToList(Strings.nullToEmpty(xff));
      String ip;
      if (ipList.size() != 0 && !"unknown".equalsIgnoreCase((String)ipList.get(0))) {
         ip = (String)ipList.get(0);
      } else {
         ip = request.getRemoteAddr();
         if (Strings.isNullOrEmpty(ip)) {
            ip = "unknown";
         }
      }

      return ip;
   }

   public static void setRequestInfo(SSOPrincipal principal, ServletRequest request) {
      ((SSOPrincipalJson)principal).setRequestIpAddress(getClientIpAddress((HttpServletRequest)request));
   }
}
