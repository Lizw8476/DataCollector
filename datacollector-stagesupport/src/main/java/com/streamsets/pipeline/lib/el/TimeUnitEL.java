package com.streamsets.pipeline.lib.el;

import com.streamsets.pipeline.api.ElConstant;
import com.streamsets.pipeline.api.ElFunction;
import com.streamsets.pipeline.api.ElParam;
import java.util.Arrays;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

public class TimeUnitEL {
   public static final String PREFIX = "unit";
   @ElConstant(
      name = "millisecond",
      description = ""
   )
   public static final TimeUnitProvider millisecond;
   @ElConstant(
      name = "second",
      description = ""
   )
   public static final TimeUnitProvider second;
   @ElConstant(
      name = "minute",
      description = ""
   )
   public static final TimeUnitProvider minute;
   @ElConstant(
      name = "hour",
      description = ""
   )
   public static final TimeUnitProvider hour;
   @ElConstant(
      name = "day",
      description = ""
   )
   public static final TimeUnitProvider day;

   private TimeUnitEL() {
   }

   @ElFunction(
      prefix = "unit",
      name = "milliseconds",
      description = "Provide a given amount of milliseconds."
   )
   public static long milliseconds(@ElParam("duration") long duration) {
      return TimeUnit.MILLISECONDS.convert(duration, TimeUnit.MILLISECONDS);
   }

   @ElFunction(
      prefix = "unit",
      name = "seconds",
      description = "Provide a given amount of seconds."
   )
   public static long seconds(@ElParam("duration") long duration) {
      return TimeUnit.SECONDS.convert(duration, TimeUnit.SECONDS);
   }

   @ElFunction(
      prefix = "unit",
      name = "toMilliseconds",
      description = "Convert a time to milliseconds."
   )
   public static long toMilliseconds(@ElParam("duration") long duration, @ElParam("unit") TimeUnitProvider unit) {
      if (unit == null) {
         throw new IllegalStateException("Time unit is mandatory");
      } else {
         return TimeUnit.MILLISECONDS.convert(duration, unit.unit);
      }
   }

   @ElFunction(
      prefix = "unit",
      name = "toSeconds",
      description = "Convert a time to seconds."
   )
   public static long toSeconds(@ElParam("duration") long duration, @ElParam("unit") TimeUnitProvider unit) {
      if (unit == null) {
         throw new IllegalStateException("Time unit is mandatory");
      } else {
         return TimeUnit.SECONDS.convert(duration, unit.unit);
      }
   }

   @ElFunction(
      prefix = "unit",
      name = "convert",
      description = "Convert a time to from one time unit to another time unit."
   )
   public static long convert(@ElParam("duration") long duration, @ElParam("source") TimeUnitProvider source, @ElParam("target") TimeUnitProvider target) {
      if (source == null) {
         throw new IllegalStateException("Source time unit is mandatory");
      } else if (target == null) {
         throw new IllegalStateException("Target time unit is mandatory");
      } else {
         return target.unit.convert(duration, source.unit);
      }
   }

   static {
      millisecond = TimeUnitEL.TimeUnitProvider.MILLISECOND;
      second = TimeUnitEL.TimeUnitProvider.SECOND;
      minute = TimeUnitEL.TimeUnitProvider.MINUTE;
      hour = TimeUnitEL.TimeUnitProvider.HOUR;
      day = TimeUnitEL.TimeUnitProvider.DAY;
   }

   public static enum TimeUnitProvider {
      MILLISECOND("millisecond", TimeUnit.MILLISECONDS),
      SECOND("second", TimeUnit.SECONDS),
      MINUTE("minute", TimeUnit.MINUTES),
      HOUR("hour", TimeUnit.HOURS),
      DAY("day", TimeUnit.DAYS);

      public final String name;
      public final TimeUnit unit;

      private TimeUnitProvider(String name, TimeUnit unit) {
         this.name = name;
         this.unit = unit;
      }

      public static Optional seek(String name) {
         return Arrays.stream(values()).filter((timeUnitProvider) -> {
            return timeUnitProvider.name.equals(name);
         }).findFirst();
      }

      // $FF: synthetic method
      private static TimeUnitProvider[] $values() {
         return new TimeUnitProvider[]{MILLISECOND, SECOND, MINUTE, HOUR, DAY};
      }
   }

   private static class TimeUnitName {
      public static final String MILLISECOND = "millisecond";
      public static final String SECOND = "second";
      public static final String MINUTE = "minute";
      public static final String HOUR = "hour";
      public static final String DAY = "day";
   }
}
