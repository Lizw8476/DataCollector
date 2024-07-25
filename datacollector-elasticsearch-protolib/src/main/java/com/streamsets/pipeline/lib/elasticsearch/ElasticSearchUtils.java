package com.streamsets.pipeline.lib.elasticsearch;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ElasticSearchUtils {
   private static final Map TIME_MAP = new HashMap();
   private static final Pattern TIME_PATTERN;

   public static long durationToNanos(String durationStr) throws IllegalArgumentException {
      Matcher m = TIME_PATTERN.matcher(durationStr);
      if (!m.matches()) {
         throw new IllegalArgumentException("Cannot parse duration");
      } else {
         long durationL = Long.parseLong(m.group(1));
         String unit = m.group(2);
         if (!TIME_MAP.containsKey(unit)) {
            throw new IllegalArgumentException(String.format("Unknown time unit: '%s'", unit));
         } else {
            return ((TimeUnit)TIME_MAP.get(unit)).toNanos(durationL);
         }
      }
   }

   private ElasticSearchUtils() {
      throw new IllegalStateException("Utility class");
   }

   static {
      TIME_MAP.put("nanos", TimeUnit.NANOSECONDS);
      TIME_MAP.put("micros", TimeUnit.MICROSECONDS);
      TIME_MAP.put("ms", TimeUnit.MILLISECONDS);
      TIME_MAP.put("", TimeUnit.SECONDS);
      TIME_MAP.put("s", TimeUnit.SECONDS);
      TIME_MAP.put("m", TimeUnit.MINUTES);
      TIME_MAP.put("h", TimeUnit.HOURS);
      TIME_MAP.put("d", TimeUnit.DAYS);
      TIME_PATTERN = Pattern.compile("(\\d+)([a-zA-Z]*)");
   }
}
