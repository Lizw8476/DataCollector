package com.streamsets.datacollector.security.usermgnt;

import java.util.List;
import java.util.regex.Pattern;

public class MD5UserLine extends UserLine {
   public static final String MODE = "MD5";
   public static final Pattern PATTERN = Pattern.compile(getUserLineRegex("MD5"));
   public static final UserLine.Hasher HASHER = (u, p) -> {
      return Hash.getMd5Hash(p);
   };

   public MD5UserLine(String value) {
      super("MD5", HASHER, value);
   }

   public MD5UserLine(String user, String email, List groups, List roles, String password) {
      super("MD5", HASHER, user, email, groups, roles, password);
   }

   protected Pattern getPattern() {
      return PATTERN;
   }
}
