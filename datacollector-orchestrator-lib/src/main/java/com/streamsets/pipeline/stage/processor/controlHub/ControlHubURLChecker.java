package com.streamsets.pipeline.stage.processor.controlHub;

public class ControlHubURLChecker {
   private static final String REGEX_UNSUPPORTED_EL = "(^http://|^https://|^)[^/]*(\\$\\{.*\\})[^/]*(/.*|$)";

   public static boolean baseUrlContainsElsInUnsupportedPosition(String url) {
      return url.matches("(^http://|^https://|^)[^/]*(\\$\\{.*\\})[^/]*(/.*|$)");
   }

   private ControlHubURLChecker() {
   }
}
