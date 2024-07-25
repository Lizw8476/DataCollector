package com.streamsets.pipeline.stage.cloudstorage.lib;

public final class GcsUtil {
   public static final String PATH_DELIMITER = "/";

   private GcsUtil() {
   }

   public static String normalizePrefix(String prefix) {
      if (prefix != null) {
         if (prefix.startsWith("/")) {
            prefix = prefix.substring("/".length());
         }

         if (!prefix.isEmpty() && !prefix.endsWith("/")) {
            prefix = prefix + "/";
         }
      }

      return prefix;
   }
}
