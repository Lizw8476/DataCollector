package com.streamsets.lib.security.http;

public class SSOUtils {
   public static String tokenForLog(String authToken) {
      if (authToken == null) {
         authToken = "null";
      }

      String fragment = authToken.length() < 16 ? authToken : authToken.substring(0, 16) + "...";
      return "TOKEN:" + fragment;
   }
}
