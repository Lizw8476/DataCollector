package com.streamsets.pipeline.lib.client;

public class Util {
   public static String createBlobName(String prefix, String uniqueId, String suffix) {
      return prefix + uniqueId + suffix;
   }
}
