package com.streamsets.datacollector.masking;

import com.google.common.hash.Hashing;
import java.nio.charset.StandardCharsets;

public abstract class PIIMasker {
   public static final String DPM_PII_MASKING_STRICT = "pii.masking.strict";
   private static final String DEFAULT_MASKED_VALUE = "<MASKED>";
   private static boolean isStrict = false;

   public static boolean isStrict() {
      return isStrict;
   }

   public static void setIsStrict(boolean isStrict) {
      PIIMasker.isStrict = isStrict;
   }

   public static Throwable maskIfNeeded(Throwable t) {
      return !isStrict ? t : internalMask(t);
   }

   private static Throwable internalMask(Throwable throwable) {
      if (throwable != null) {
         String message = throwable.getClass().getName() + " " + "<MASKED>";
         Throwable temp = new Throwable(message, maskIfNeeded(throwable.getCause()));
         temp.setStackTrace(throwable.getStackTrace());
         throwable = temp;
      }

      return throwable;
   }

   public static String maskIfNeededByHash(String value) {
      return isStrict && value != null ? computeHash(value) : value;
   }

   public static String maskIfNeededByDefaultValue(String value) {
      return isStrict && value != null ? "<MASKED>" : value;
   }

   private static String computeHash(String value) {
      return "<" + Hashing.sha256().hashString(value, StandardCharsets.UTF_8) + ">";
   }
}
