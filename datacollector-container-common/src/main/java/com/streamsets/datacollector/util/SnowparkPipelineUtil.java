package com.streamsets.datacollector.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public abstract class SnowparkPipelineUtil {
   private static final Pattern USER_SUFFIX_PATTERN = Pattern.compile(".+?__(?<ORG>[^@]+)__(?<FULLUSER>[^@]+@\\k<ORG>)$");

   private SnowparkPipelineUtil() {
   }

   public static String parseUserSuffixFromSnowparkPipelineId(String pipelineId) {
      Matcher matcher = USER_SUFFIX_PATTERN.matcher(pipelineId);
      return matcher.matches() ? matcher.group("FULLUSER") : null;
   }
}
