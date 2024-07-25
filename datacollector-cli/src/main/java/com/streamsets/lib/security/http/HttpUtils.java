package com.streamsets.lib.security.http;

import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;

public class HttpUtils {
   public static String getLoginCookieName() {
      return "SS-SSO-LOGIN";
   }

   public static Cookie getLoginCookie(HttpServletRequest req) {
      Cookie[] cookies = req.getCookies();
      if (cookies != null) {
         String authCookieName = getLoginCookieName();
         Cookie[] var3 = cookies;
         int var4 = cookies.length;

         for(int var5 = 0; var5 < var4; ++var5) {
            Cookie cookie = var3[var5];
            if (cookie.getName().equals(authCookieName)) {
               return cookie;
            }
         }
      }

      return null;
   }
}
