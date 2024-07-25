package com.streamsets.datacollector.security.usermgnt;

import java.util.List;
import java.util.regex.Pattern;

public class ClearUserLine extends UserLine {
   public static final String MODE = "";
   public static final Pattern PATTERN = Pattern.compile(getUserLineRegex(""));
   public static final UserLine.Hasher HASHER = (u, p) -> {
      return p;
   };

   public ClearUserLine(String value) {
      super("", HASHER, value);
   }

   public ClearUserLine(String user, String email, List groups, List roles, String password) {
      super("", HASHER, user, email, groups, roles, password);
   }

   protected Pattern getPattern() {
      return PATTERN;
   }
}
