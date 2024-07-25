package com.streamsets.pipeline.api.impl;

import java.text.DateFormat;
import java.text.DecimalFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import org.jetbrains.annotations.Nullable;

public final class Utils {
   private static final Map TEMPLATES = new ConcurrentHashMap();
   private static final String TOKEN = "{}";
   private static final String PADDING = "000000000000000000000000000000000000";
   private static final TimeZone UTC = TimeZone.getTimeZone("UTC");
   private static final String ISO8601_UTC_MASK = "yyyy-MM-dd'T'HH:mm'Z'";
   private static Callable sdcIdCallable;

   Utils() {
   }

   public static Object checkNotNull(@Nullable Object value, Object varName) {
      if (value == null) {
         throw new NullPointerException(format("{} cannot be null", varName));
      } else {
         return value;
      }
   }

   public static void checkArgument(boolean expression, @Nullable Object msg) {
      if (!expression) {
         throw new IllegalArgumentException(String.valueOf(msg));
      }
   }

   public static void checkState(boolean expression, @Nullable Object msg) {
      if (!expression) {
         throw new IllegalStateException(String.valueOf(msg));
      }
   }

   static String[] prepareTemplate(String template) {
      List list = new ArrayList();
      int pos = 0;

      for(int nextToken = template.indexOf("{}", pos); nextToken > -1 && pos < template.length(); nextToken = template.indexOf("{}", pos)) {
         list.add(template.substring(pos, nextToken));
         pos = nextToken + "{}".length();
      }

      list.add(template.substring(pos));
      return (String[])list.toArray(new String[list.size()]);
   }

   public static String format(String template, Object... args) {
      String[] templateArr = (String[])TEMPLATES.get(template);
      if (templateArr == null) {
         templateArr = prepareTemplate(template);
         TEMPLATES.put(template, templateArr);
      }

      StringBuilder sb = new StringBuilder(template.length() * 2);

      for(int i = 0; i < templateArr.length; ++i) {
         sb.append(templateArr[i]);
         if (args != null && i < templateArr.length - 1) {
            sb.append(i < args.length ? args[i] : "{}");
         }
      }

      return sb.toString();
   }

   public static Object formatL(final String template, final Object... args) {
      return new Object() {
         public String toString() {
            return Utils.format(template, args);
         }
      };
   }

   public static String intToPaddedString(int value, int pad) {
      StringBuilder sb = new StringBuilder();
      sb.append(value);
      int padding = pad - sb.length();
      if (padding > 0) {
         sb.insert(0, "000000000000000000000000000000000000".subSequence(0, padding));
      }

      return sb.toString();
   }

   private static DateFormat getISO8601DateFormat() {
      DateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm'Z'");
      dateFormat.setLenient(false);
      dateFormat.setTimeZone(UTC);
      return dateFormat;
   }

   public static Date parse(String str) throws ParseException {
      return getISO8601DateFormat().parse(str);
   }

   public static ZonedDateTime parseZoned(String str) {
      return ZonedDateTime.parse(str, DateTimeFormatter.ISO_ZONED_DATE_TIME);
   }

   public static String format(ZonedDateTime zonedDateTime) {
      return zonedDateTime.format(DateTimeFormatter.ISO_ZONED_DATE_TIME);
   }

   public static String humanReadableInt(long number) {
      DecimalFormat oneDecimal = new DecimalFormat("0.0");
      long absNumber = Math.abs(number);
      String prefix = number < 0L ? "-" : "";
      if (absNumber < 1000L) {
         return number + " bytes";
      } else {
         double result;
         String suffix;
         if ((double)absNumber < 1000000.0) {
            result = (double)number / 1000.0;
            suffix = " KB";
         } else if ((double)absNumber < 1.0E9) {
            result = (double)number / 1000000.0;
            suffix = " MB";
         } else {
            result = (double)number / 1.0E9;
            suffix = " GB";
         }

         return prefix + oneDecimal.format(result) + suffix;
      }
   }

   public static void setSdcIdCallable(Callable callable) {
      sdcIdCallable = callable;
   }

   public static String getSdcId() {
      checkState(sdcIdCallable != null, "sdcIdCallable has not been set");

      try {
         return (String)sdcIdCallable.call();
      } catch (Exception var1) {
         throw new RuntimeException(format("SDC ID Callable threw an unexpected exception: {}", var1.toString(), var1));
      }
   }
}
