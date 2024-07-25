package com.streamsets.datacollector.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class JvmOptionRedactor {
   private static final Pattern passwordOption = Pattern.compile("^-([^=]*password[^=]*)=.*$", 2);

   public static String redactPassword(String option) {
      Matcher matcher = passwordOption.matcher(option);
      return matcher.matches() ? matcher.replaceAll("-$1=REDACTED") : option;
   }
}
