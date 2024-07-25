package com.streamsets.pipeline.stage.common.mongodb.atlas;

import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class MongoDBUtil {
   private MongoDBUtil() {
   }

   public static String nullJoin(String delim, String... items) {
      return (String)Stream.of(items).filter((s) -> {
         return s != null && !s.isEmpty() && !s.equals(delim);
      }).collect(Collectors.joining(delim));
   }

   public static String prepend(String delim, String item) {
      return !item.startsWith(delim) ? delim + item : item;
   }

   public static String addToPath(String delim, String path, String key) {
      return prepend(delim, nullJoin(delim, path, key));
   }

   public static boolean objectIsEmpty(Object o) {
      return o == null || o instanceof String && ((String)o).trim().isEmpty();
   }

   public static boolean parameterHasExpression(String param) {
      return param.contains("${");
   }

   public static String[] splitNamespace(String namespace) {
      int separatorPosition = namespace.indexOf(".");
      String[] split;
      if (separatorPosition != -1) {
         split = new String[]{namespace.substring(0, separatorPosition), namespace.substring(separatorPosition + 1)};
      } else {
         split = new String[]{namespace};
      }

      return split;
   }
}
