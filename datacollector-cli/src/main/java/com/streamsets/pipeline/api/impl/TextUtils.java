package com.streamsets.pipeline.api.impl;

public class TextUtils {
   public static final String VALID_NAME = "[0-9A-Za-z_\\s]+";

   private TextUtils() {
   }

   public static boolean isValidName(String name) {
      if (name != null && !name.isEmpty()) {
         for(int i = 0; i < name.length(); ++i) {
            char c = name.charAt(i);
            if (!Character.isWhitespace(c) && !Character.isLetterOrDigit(c) && c != '_') {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }
}
