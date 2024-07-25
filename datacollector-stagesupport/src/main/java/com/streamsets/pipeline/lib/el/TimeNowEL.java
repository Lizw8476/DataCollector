package com.streamsets.pipeline.lib.el;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.streamsets.pipeline.api.ElConstant;
import com.streamsets.pipeline.api.ElFunction;
import com.streamsets.pipeline.api.ElParam;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.Optional;
import java.util.TimeZone;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.apache.commons.lang3.tuple.ImmutableTriple;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.commons.lang3.tuple.Triple;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TimeNowEL {
   @ElConstant(
      name = "lenient",
      description = ""
   )
   public static final ResolverStyleProvider lenient;
   @ElConstant(
      name = "smart",
      description = ""
   )
   public static final ResolverStyleProvider smart;
   @ElConstant(
      name = "strict",
      description = ""
   )
   public static final ResolverStyleProvider strict;
   private static final Logger LOG;
   public static final String TIME_CONTEXT_VAR = "time";
   public static final String TIME_NOW_CONTEXT_VAR = "time_now";
   public static final String TIME_NOW_NUMBER_CONTEXT_VAR = "time_nowNumber";
   public static final String TIME_NOW_NANO_INSTANT_CONTEXT_VAR = "time_now_nano_instant";
   public static final String TIME_NOW_NANO_ZONED_INSTANT_CONTEXT_VAR = "time_now_nano_zoned_instant";
   public static final String TIME_NOW_NANO_TIMESTAMP_NUMBER_CONTEXT_VAR = "time_now_nano_timestamp_number";
   public static final String TIME_NOW_NANO_TIMESTAMP_STRING_CONTEXT_VAR = "time_now_nano_timestamp_string";
   public static final int NANOS_TO_MILLIS_ADJUSTMENT = 1000000;
   public static final String OFFSET_VALUE_NANO_SEPARATOR = "<n>";
   private static final double NANOS_PER_SECOND = 1.0E9;
   private static final long NANOS_PER_MILLIS = 1000000L;
   private static final long MILLIS_PER_SECOND = 1000L;
   private static final long SECONDS_PER_MINUTE = 60L;
   private static final long MINUTES_PER_HOUR = 60L;
   private static final long DAYS_IN_WEEK = 7L;
   private static final long MONTHS_IN_YEAR = 12L;
   private static final long MONTHS_IN_QUARTER = 3L;
   public static final String VARIABLES = "variables";
   public static final String NAMESPACE = "timestamp";
   public static final String LOCATOR = "_";
   public static final String FUNCTION_NOW_DATE = "nowDate";
   public static final String FUNCTION_NOW_DATE_VARIABLE;
   public static final String FUNCTION_NOW_LOCAL = "nowLocal";
   public static final String FUNCTION_NOW_LOCAL_VARIABLE;
   public static final String FUNCTION_NOW_ZONED = "nowZoned";
   public static final String FUNCTION_NOW_ZONED_VARIABLE;
   public static final String FUNCTION_NOW_MILLISECONDS = "nowMilliseconds";
   public static final String FUNCTION_NOW_MILLISECONDS_VARIABLE;
   public static final String FUNCTION_NOW_MILLISECONDS_STRING = "nowMillisecondsString";
   public static final String FUNCTION_NOW_MILLISECONDS_STRING_VARIABLE;
   public static final String FUNCTION_NOW_NANOSECONDS = "nowNanoseconds";
   public static final String FUNCTION_NOW_NANOSECONDS_VARIABLE;
   public static final String FUNCTION_NOW_NANOSECONDS_STRING = "nowNanosecondsString";
   public static final String FUNCTION_NOW_NANOSECONDS_STRING_VARIABLE;
   public static final String FUNCTION_EXTRACT_STRING_FROM_DATE = "extractStringFromDate";
   public static final String FUNCTION_EXTRACT_STRING_FROM_DATE_VARIABLE;
   public static final String FUNCTION_EXTRACT_STRING_FROM_DATE_WITH_RESOLVER = "extractStringFromDateWithResolver";
   public static final String FUNCTION_EXTRACT_STRING_FROM_DATE_WITH_RESOLVER_VARIABLE;
   public static final String FUNCTION_EXTRACT_STRING_FROM_DATE_AND_ZONE = "extractStringFromDateAndZone";
   public static final String FUNCTION_EXTRACT_STRING_FROM_DATE_AND_ZONE_VARIABLE;
   public static final String FUNCTION_EXTRACT_STRING_FROM_DATE_AND_ZONE_WITH_RESOLVER = "extractStringFromDateAndZoneWithResolver";
   public static final String FUNCTION_EXTRACT_STRING_FROM_DATE_AND_ZONE_WITH_RESOLVER_VARIABLE_;
   public static final String FUNCTION_EXTRACT_LONG_FROM_DATE = "extractLongFromDate";
   public static final String FUNCTION_EXTRACT_LONG_FROM_DATE_VARIABLE;
   public static final String FUNCTION_EXTRACT_LONG_FROM_DATE_WITH_RESOLVER = "extractLongFromDateWithResolver";
   public static final String FUNCTION_EXTRACT_LONG_FROM_DATE_WITH_RESOLVER_VARIABLE;
   public static final String FUNCTION_CREATE_DATE_FROM_STRING = "createDateFromString";
   public static final String FUNCTION_CREATE_DATE_FROM_STRING_VARIABLE;
   public static final String FUNCTION_CREATE_DATE_FROM_STRING_WITH_RESOLVER = "createDateFromStringWithResolver";
   public static final String FUNCTION_CREATE_DATE_FROM_STRING_WITH_RESOLVER_VARIABLE;
   public static final String FUNCTION_CREATE_DATE_FROM_STRING_AND_ZONE = "createDateFromStringAndZone";
   public static final String FUNCTION_CREATE_DATE_FROM_STRING_AND_ZONE_VARIABLE;
   public static final String FUNCTION_CREATE_DATE_FROM_STRING_AND_ZONE_WITH_RESOLVER = "createDateFromStringAndZoneWithResolver";
   public static final String FUNCTION_CREATE_DATE_FROM_STRING_AND_ZONE_WITH_RESOLVER_VARIABLE;
   private static final long MILLISECONDS_PER_SECOND = 1000L;
   private static final double NANOSECONDS_PER_SECOND = 1.0E9;
   private static final LoadingCache dateTimeFormatterCache;
   private static final LoadingCache zonedDateTimeFormatterCache;

   private TimeNowEL() {
   }

   @ElFunction(
      prefix = "time",
      name = "now",
      description = "Creates a Number object (date and time to milliseconds precision) set to the current time."
   )
   public static Date getTimeNowFunc() {
      Date now = (Date)ELEval.getVariablesInScope().getContextVariable("time_now");
      if (null == now) {
         now = new Date();
      }

      return now;
   }

   @ElFunction(
      prefix = "time",
      name = "nowNumber",
      description = "Creates a Date object (date and time to milliseconds precision) set to the current time."
   )
   public static Long getTimeNowNumberFunc() {
      Long now = (Long)ELEval.getVariablesInScope().getContextVariable("time_nowNumber");
      if (null == now) {
         now = System.currentTimeMillis();
      }

      return now;
   }

   @ElFunction(
      prefix = "time",
      name = "nowNanoInstant",
      description = "Creates a LocalDateTime object (date and time to nanoseconds precision) set to the current time."
   )
   public static LocalDateTime getNowNanoInstantFunc() {
      LocalDateTime now = (LocalDateTime)ELEval.getVariablesInScope().getContextVariable("time_now_nano_instant");
      if (null == now) {
         now = LocalDateTime.now();
      }

      return now;
   }

   @ElFunction(
      prefix = "time",
      name = "nowNanoZonedInstant",
      description = "Creates a ZonedDateTime object (date and time to nanoseconds precision) set to the current time."
   )
   public static ZonedDateTime getNowNanoZonedInstantFunc() {
      ZonedDateTime now = (ZonedDateTime)ELEval.getVariablesInScope().getContextVariable("time_now_nano_zoned_instant");
      if (null == now) {
         now = ZonedDateTime.now();
      }

      return now;
   }

   @ElFunction(
      prefix = "time",
      name = "nowNanoTimestampNumber",
      description = "Creates a Number object (epoch nanoseconds) set to the current time."
   )
   public static Double getNowNanoTimestampNumberFunc() {
      Double now = (Double)ELEval.getVariablesInScope().getContextVariable("time_now_nano_timestamp_number");
      if (null == now) {
         Instant instant = Instant.now();
         now = (double)(instant.toEpochMilli() / 1000L) * 1.0E9 + (double)instant.getNano();
      }

      return now;
   }

   @ElFunction(
      prefix = "time",
      name = "nowNanoTimestampString",
      description = "Creates a String object (epoch nanoseconds) set to the current time."
   )
   public static String getNowNanoTimestampStringFunc() {
      String now = (String)ELEval.getVariablesInScope().getContextVariable("time_now_nano_timestamp_string");
      if (null == now) {
         Instant instant = Instant.now();
         now = BigDecimal.valueOf((double)instant.toEpochMilli() / 1000.0 * 1.0E9 + (double)instant.getNano()).toPlainString();
      }

      return now;
   }

   @ElFunction(
      prefix = "time",
      name = "trimDate",
      description = "Set date portion of datetime expression to January 1, 1970"
   )
   public static Date trimDate(@ElParam("datetime") Date in) {
      if (in == null) {
         return null;
      } else {
         Date ret = new Date(in.getTime());
         ret.setYear(70);
         ret.setMonth(0);
         ret.setDate(1);
         return ret;
      }
   }

   @ElFunction(
      prefix = "time",
      name = "trimTime",
      description = "Set time portion of datetime expression to 00:00:00"
   )
   public static Date trimTime(@ElParam("datetime") Date in) {
      if (in == null) {
         return null;
      } else {
         Date ret = new Date(in.getTime());
         ret.setHours(0);
         ret.setMinutes(0);
         ret.setSeconds(0);
         return ret;
      }
   }

   public static void setTimeNowInContext(ELVars variables, Date now) {
      Utils.checkNotNull(variables, "variables");
      variables.addContextVariable("time_now", now);
   }

   @ElFunction(
      prefix = "time",
      name = "millisecondsToDateTime",
      description = "Convert epoch in milliseconds to DateTime"
   )
   public static Date millisecondsToDateTime(@ElParam("long") long in) {
      return new Date(in);
   }

   @ElFunction(
      prefix = "time",
      name = "dateTimeToMilliseconds",
      description = "Convert DateTime to epoch in milliseconds"
   )
   public static long dateTimeToMilliseconds(@ElParam("datetime") Date in) {
      return in == null ? 0L : in.getTime();
   }

   @ElFunction(
      prefix = "time",
      name = "timeZoneOffset",
      description = "Return timezone's offset in milliseconds. Pass empty timezone to get offset for 'current' timezone."
   )
   public static long timeZoneOffset(@ElParam("timezone") String timeZone) {
      return timeZoneOffsetInternal(timeZone, null);
   }

   @ElFunction(
      prefix = "time",
      name = "dateTimeZoneOffset",
      description = "Return timezone's offset in milliseconds of given date and timezone. Pass empty timezone to get offset for 'current' timezone."
   )
   public static long timeZoneOffset(@ElParam("date") Date date, @ElParam("timezone") String timeZone) {
      return timeZoneOffsetInternal(timeZone, date);
   }

   public static long timeZoneOffsetInternal(String timeZone, Date date) {
      TimeZone tz;
      if (timeZone != null && !timeZone.isEmpty()) {
         tz = TimeZone.getTimeZone(timeZone);
         if ("GMT".equals(tz.getID()) && !"GMT".equals(timeZone)) {
            throw new IllegalArgumentException("Unknown timezone: " + timeZone);
         }
      } else {
         tz = TimeZone.getDefault();
      }

      Calendar calendar = Calendar.getInstance(tz);
      if (date != null) {
         calendar.setTimeInMillis(date.getTime());
      }

      return (long)(calendar.get(15) + calendar.get(16));
   }

   @ElFunction(
      prefix = "time",
      name = "extractStringFromDate",
      description = "Format a date into a string, based on an output format specification"
   )
   public static String millisecondsToStringDate(@ElParam("datetime") Date in, @ElParam("string") String outputFormat) {
      if (in != null && outputFormat != null && !outputFormat.isEmpty()) {
         SimpleDateFormat formatter = new SimpleDateFormat(outputFormat);
         return formatter.format(in);
      } else {
         return "";
      }
   }

   @ElFunction(
      prefix = "time",
      name = "extractLongFromDate",
      description = "Format a date into a long, based on an output format specification"
   )
   public static long milliSecondsToLongDate(@ElParam("datetime") Date in, @ElParam("string") String outputFormat) throws NumberFormatException {
      if (in != null && outputFormat != null && !outputFormat.isEmpty()) {
         SimpleDateFormat formatter = new SimpleDateFormat(outputFormat);
         String str = formatter.format(in);
         String value = str.replaceAll("[^0-9]", "");
         return Long.parseLong(value);
      } else {
         return 0L;
      }
   }

   @ElFunction(
      prefix = "time",
      name = "extractDateFromString",
      description = "Format a String date into a date."
   )
   public static Date extractDateFromString(@ElParam("dateTimeString") String dateTimeString, @ElParam("dateFormat") String dateFormat) throws ParseException {
      if (StringUtils.isEmpty(dateTimeString)) {
         LOG.error(Utils.format("Invalid parameter - Date String is null/empty", new Object[0]));
         return null;
      } else if (StringUtils.isEmpty(dateFormat)) {
         LOG.error(Utils.format("Invalid parameter - Date Format is null/empty", new Object[0]));
         return null;
      } else {
         SimpleDateFormat simpleDateFormat = new SimpleDateFormat(dateFormat, Locale.US);
         simpleDateFormat.setLenient(false);
         return simpleDateFormat.parse(dateTimeString);
      }
   }

   @ElFunction(
      prefix = "time",
      name = "extractNanosecondsFromString",
      description = "Formats a String date up to nanoseconds precision into a String of this format if nanoseconds > 0: millis_from_epoch<n>nanoseconds, otherwise it returns millis_from_epoch"
   )
   public static String extractNanosecondsFromString(@ElParam("dateTimeString") String dateTimeString) {
      if (StringUtils.isEmpty(dateTimeString)) {
         LOG.error(Utils.format("Invalid parameter - Date String is null/empty", new Object[0]));
         return "";
      } else {
         Timestamp sqlTimestamp = Timestamp.valueOf(dateTimeString);
         int nanosWithoutMillis = sqlTimestamp.getNanos() % 1000000;
         String nanosWithoutMillisStr = nanosWithoutMillis > 0 ? String.valueOf(nanosWithoutMillis) : "";
         return !nanosWithoutMillisStr.isEmpty() ? String.format("%d%s%s", sqlTimestamp.getTime(), "<n>", nanosWithoutMillisStr) : String.format("%d", sqlTimestamp.getTime());
      }
   }

   @ElFunction(
      prefix = "time",
      name = "extractStringFromDateTZ",
      description = "Format a Date into a string date, adjusting for time zone."
   )
   public static String extractStringFromDateTZ(@ElParam("datetime") Date in, @ElParam("timezone") String timeZone, @ElParam("dateFormat") String outputFormat) {
      if (in == null) {
         LOG.error(Utils.format("Invalid parameter - Date is null", new Object[0]));
         return "";
      } else if (!StringUtils.isEmpty(outputFormat) && !StringUtils.isEmpty(timeZone)) {
         TimeZone tz = TimeZone.getTimeZone(timeZone);
         if ("GMT".equals(tz.getID()) && !"GMT".equals(timeZone)) {
            LOG.error(Utils.format("Error matching time zone/invalid timezone. '{}' returning empty ", new Object[]{timeZone}));
            return "";
         } else {
            SimpleDateFormat formatter;
            try {
               formatter = new SimpleDateFormat(outputFormat);
            } catch (IllegalArgumentException var6) {
               LOG.error(Utils.format("SimpleDateFormatter error.  Invalid outputFormat '{}' or timezone '{}'", new Object[]{outputFormat, timeZone, var6}));
               return "";
            }

            formatter.setTimeZone(tz);
            return formatter.format(in);
         }
      } else {
         LOG.error(Utils.format("Invalid parameter - outputFormat or timeZone", new Object[0]));
         return "";
      }
   }

   @ElFunction(
      prefix = "time",
      name = "createDateFromStringTZ",
      description = "Change String Date / append Timezone to a datetime object"
   )
   public static Date createDateFromStringTZ(@ElParam("Date as String") String inDate, @ElParam("TimeZone") String timeZone, @ElParam("Date String's Format") String inFormat) {
      if (!StringUtils.isEmpty(inFormat) && !StringUtils.isEmpty(timeZone) && !StringUtils.isEmpty(inDate)) {
         TimeZone tz = TimeZone.getTimeZone(timeZone);
         if ("GMT".equals(tz.getID()) && !"GMT".equals(timeZone)) {
            LOG.error(Utils.format("Invalid timezone. '{}'", new Object[]{timeZone}));
            return null;
         } else {
            try {
               SimpleDateFormat formatter = new SimpleDateFormat(inFormat);
               formatter.setTimeZone(tz);
               return formatter.parse(inDate);
            } catch (ParseException | IllegalArgumentException var5) {
               LOG.error(Utils.format("Date formatting error.  Invalid date '{}', timezone '{}' or format '{}'", new Object[]{inDate, timeZone, inFormat, var5}));
               return null;
            }
         }
      } else {
         return null;
      }
   }

   @ElFunction(
      prefix = "time",
      name = "dateAddition",
      description = "Return addition of the date and the date interval"
   )
   public static Date dateAddition(@ElParam("intervalType") IntervalType intervalType, @ElParam("number") BigDecimal number, @ElParam("date") Date date) throws Exception {
      LocalDateTime dateTime = LocalDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault());
      return Date.from(addDate(dateTime, intervalType, number).atZone(ZoneId.systemDefault()).toInstant());
   }

   private static LocalDateTime addDate(LocalDateTime dateTime, IntervalType intervalType, BigDecimal number) throws Exception {
      long integerValue = number.longValue();
      BigDecimal decimalValue = number.remainder(BigDecimal.ONE);
      switch (intervalType) {
         case YEAR:
            dateTime = dateTime.plusYears(integerValue);
            if (decimalValue.compareTo(BigDecimal.ZERO) != 0) {
               decimalValue = decimalValue.multiply(BigDecimal.valueOf(12L));
               dateTime = addDate(dateTime, IntervalType.MONTH, decimalValue);
            }
            break;
         case QUARTER:
            dateTime = dateTime.plusMonths(integerValue * 3L);
            if (decimalValue.compareTo(BigDecimal.ZERO) != 0) {
               decimalValue = decimalValue.multiply(BigDecimal.valueOf(3L));
               dateTime = addDate(dateTime, IntervalType.MONTH, decimalValue);
            }
            break;
         case MONTH:
            dateTime = dateTime.plusMonths(integerValue);
            if (decimalValue.compareTo(BigDecimal.ZERO) != 0) {
               YearMonth yearMonthObject = YearMonth.of(dateTime.getYear(), dateTime.getMonth());
               int daysInMonth = yearMonthObject.lengthOfMonth();
               decimalValue = decimalValue.multiply(BigDecimal.valueOf((long)daysInMonth));
               dateTime = addDate(dateTime, IntervalType.DAY, decimalValue);
            }
            break;
         case WEEK:
            dateTime = dateTime.plusWeeks(integerValue);
            if (decimalValue.compareTo(BigDecimal.ZERO) != 0) {
               decimalValue = decimalValue.multiply(BigDecimal.valueOf(7L));
               dateTime = addDate(dateTime, IntervalType.DAY, decimalValue);
            }
            break;
         case DAY_OF_YEAR:
         case DAY:
         case WEEKDAY:
            dateTime = dateTime.plusDays(integerValue);
            if (decimalValue.compareTo(BigDecimal.ZERO) != 0) {
               LocalDate localDate = dateTime.toLocalDate();
               long hoursInDay = ChronoUnit.HOURS.between(localDate.atStartOfDay(), localDate.plusDays(1L).atStartOfDay());
               decimalValue = decimalValue.multiply(BigDecimal.valueOf(hoursInDay));
               dateTime = addDate(dateTime, IntervalType.HOUR, decimalValue);
            }
            break;
         case HOUR:
            dateTime = dateTime.plusHours(integerValue);
            if (decimalValue.compareTo(BigDecimal.ZERO) != 0) {
               decimalValue = decimalValue.multiply(BigDecimal.valueOf(60L));
               dateTime = addDate(dateTime, IntervalType.MINUTE, decimalValue);
            }
            break;
         case MINUTE:
            dateTime = dateTime.plusMinutes(integerValue);
            if (decimalValue.compareTo(BigDecimal.ZERO) != 0) {
               decimalValue = decimalValue.multiply(BigDecimal.valueOf(60L));
               dateTime = addDate(dateTime, IntervalType.SECOND, decimalValue);
            }
            break;
         case SECOND:
            dateTime = dateTime.plusSeconds(integerValue);
            if (decimalValue.compareTo(BigDecimal.ZERO) != 0) {
               decimalValue = decimalValue.multiply(BigDecimal.valueOf(1000L));
               dateTime = addDate(dateTime, IntervalType.MILLISECOND, decimalValue);
            }
            break;
         case MILLISECOND:
            dateTime = dateTime.plusNanos(integerValue * 1000000L);
            if (decimalValue.compareTo(BigDecimal.ZERO) != 0) {
               LOG.warn("EL function dateAddition: ignoring higher than milliseconds precision in the added interval");
            }
            break;
         default:
            throw new Exception("Invalid interval type: " + intervalType);
      }

      return dateTime;
   }

   @ElFunction(
      prefix = "time",
      name = "dateDifference",
      description = "Return difference of dates in the unit interval specified"
   )
   public static long dateDifference(@ElParam("intervalType") IntervalType intervalType, @ElParam("datetime") Date date1, @ElParam("datetime") Date date2) throws Exception {
      LocalDateTime localDateTime1 = LocalDateTime.ofInstant(date1.toInstant(), ZoneId.systemDefault());
      LocalDateTime localDateTime2 = LocalDateTime.ofInstant(date2.toInstant(), ZoneId.systemDefault());
      switch (intervalType) {
         case YEAR:
            return ChronoUnit.YEARS.between(localDateTime2, localDateTime1);
         case QUARTER:
            long differenceInTime = ChronoUnit.MONTHS.between(localDateTime2, localDateTime1);
            return differenceInTime / 3L;
         case MONTH:
            return ChronoUnit.MONTHS.between(localDateTime2, localDateTime1);
         case WEEK:
            return ChronoUnit.WEEKS.between(localDateTime2, localDateTime1);
         case DAY_OF_YEAR:
         case DAY:
         case WEEKDAY:
            return ChronoUnit.DAYS.between(localDateTime2, localDateTime1);
         case HOUR:
            return ChronoUnit.HOURS.between(localDateTime2, localDateTime1);
         case MINUTE:
            return ChronoUnit.MINUTES.between(localDateTime2, localDateTime1);
         case SECOND:
            return ChronoUnit.SECONDS.between(localDateTime2, localDateTime1);
         case MILLISECOND:
            return ChronoUnit.MILLIS.between(localDateTime2, localDateTime1);
         default:
            throw new Exception("Invalid interval type : " + intervalType);
      }
   }

   private static LoadingCache buildDateTimeFormatterCache() {
      return CacheBuilder.newBuilder().maximumSize(8192L).expireAfterWrite(1L, TimeUnit.HOURS).build(new CacheLoader<Pair, DateTimeFormatter>() {
         public @NotNull DateTimeFormatter load(@NotNull Pair key) {
            DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern((String)key.getLeft());
            if (((ResolverStyleProvider)key.getRight()).style != null) {
               dateTimeFormatter = dateTimeFormatter.withResolverStyle(((ResolverStyleProvider)key.getRight()).style);
            }

            return dateTimeFormatter;
         }
      });
   }

   private static LoadingCache buildZonedDateTimeFormatterCache() {
      return CacheBuilder.newBuilder().maximumSize(8192L).expireAfterWrite(1L, TimeUnit.HOURS).build(new CacheLoader<Triple, DateTimeFormatter>() {
         public @NotNull DateTimeFormatter load(@NotNull Triple key) {
            DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern((String)key.getLeft()).withZone((ZoneId)key.getRight());
            if (((ResolverStyleProvider)key.getMiddle()).style != null) {
               dateTimeFormatter = dateTimeFormatter.withResolverStyle(((ResolverStyleProvider)key.getMiddle()).style);
            }

            return dateTimeFormatter;
         }
      });
   }

   private static String toContext(String function) {
      return "timestamp_" + function;
   }

   @ElFunction(
      prefix = "timestamp",
      name = "nowDate",
      description = "Creates a Date set to the current date/time."
   )
   public static Date nowDate() {
      Date nowDate = (Date)ELEval.getVariablesInScope().getContextVariable(FUNCTION_NOW_DATE_VARIABLE);
      return nowDate == null ? new Date() : nowDate;
   }

   public static void setNowDateInContext(ELVars variables, Date nowDate) {
      Utils.checkNotNull(variables, "variables");
      variables.addContextVariable(FUNCTION_NOW_DATE_VARIABLE, nowDate);
   }

   @ElFunction(
      prefix = "timestamp",
      name = "nowLocal",
      description = "Creates a LocalDateTime set to the current date/time."
   )
   public static LocalDateTime nowLocal() {
      LocalDateTime nowLocal = (LocalDateTime)ELEval.getVariablesInScope().getContextVariable(FUNCTION_NOW_LOCAL_VARIABLE);
      return nowLocal == null ? LocalDateTime.now() : nowLocal;
   }

   public static void setNowLocalInContext(ELVars variables, LocalDateTime nowLocal) {
      Utils.checkNotNull(variables, "variables");
      variables.addContextVariable(FUNCTION_NOW_LOCAL_VARIABLE, nowLocal);
   }

   @ElFunction(
      prefix = "timestamp",
      name = "nowZoned",
      description = "Creates a ZonedDateTime set to the current date/time."
   )
   public static ZonedDateTime nowZoned() {
      ZonedDateTime now = (ZonedDateTime)ELEval.getVariablesInScope().getContextVariable(FUNCTION_NOW_ZONED_VARIABLE);
      return now == null ? ZonedDateTime.now() : now;
   }

   public static void setNowZonedInContext(ELVars variables, ZonedDateTime nowZoned) {
      Utils.checkNotNull(variables, "variables");
      variables.addContextVariable(FUNCTION_NOW_ZONED_VARIABLE, nowZoned);
   }

   @ElFunction(
      prefix = "timestamp",
      name = "nowMilliseconds",
      description = "Creates a Long set to the current date/time with milliseconds precision."
   )
   public static Long nowMilliseconds() {
      Long nowMilliseconds = (Long)ELEval.getVariablesInScope().getContextVariable(FUNCTION_NOW_MILLISECONDS_VARIABLE);
      return nowMilliseconds == null ? System.currentTimeMillis() : nowMilliseconds;
   }

   public static void setNowZonedInContext(ELVars variables, Long nowMilliseconds) {
      Utils.checkNotNull(variables, "variables");
      variables.addContextVariable(FUNCTION_NOW_MILLISECONDS_VARIABLE, nowMilliseconds);
   }

   @ElFunction(
      prefix = "timestamp",
      name = "nowMillisecondsString",
      description = "Creates an String set to the current date/time with milliseconds precision."
   )
   public static String nowMillisecondsString() {
      String nowMillisecondsString = (String)ELEval.getVariablesInScope().getContextVariable(FUNCTION_NOW_MILLISECONDS_STRING_VARIABLE);
      return nowMillisecondsString == null ? Long.toString(System.currentTimeMillis()) : nowMillisecondsString;
   }

   public static void setNowMillisecondsStringInContext(ELVars variables, String nowMillisecondsString) {
      Utils.checkNotNull(variables, "variables");
      variables.addContextVariable(FUNCTION_NOW_MILLISECONDS_STRING_VARIABLE, nowMillisecondsString);
   }

   @ElFunction(
      prefix = "timestamp",
      name = "nowNanoseconds",
      description = "Creates a Double set to the current date/time with nanoseconds precision."
   )
   public static Double nowNanoseconds() {
      Double nowNanoseconds = (Double)ELEval.getVariablesInScope().getContextVariable(FUNCTION_NOW_NANOSECONDS_VARIABLE);
      if (nowNanoseconds == null) {
         Instant instant = Instant.now();
         nowNanoseconds = (double)(instant.toEpochMilli() / 1000L) * 1.0E9 + (double)instant.getNano();
      }

      return nowNanoseconds;
   }

   public static void setNowNanosecondsInContext(ELVars variables, Double nowNanoseconds) {
      Utils.checkNotNull(variables, "variables");
      variables.addContextVariable(FUNCTION_NOW_NANOSECONDS_VARIABLE, nowNanoseconds);
   }

   @ElFunction(
      prefix = "timestamp",
      name = "nowNanosecondsString",
      description = "Creates an String set to the current date/time with nanoseconds precision."
   )
   public static String nowNanosecondsString() {
      String nowNanosecondsString = (String)ELEval.getVariablesInScope().getContextVariable(FUNCTION_NOW_NANOSECONDS_STRING_VARIABLE);
      if (nowNanosecondsString == null) {
         Instant instant = Instant.now();
         nowNanosecondsString = BigDecimal.valueOf((double)instant.toEpochMilli() / 1000.0 * 1.0E9 + (double)instant.getNano()).toPlainString();
      }

      return nowNanosecondsString;
   }

   public static void setNowNanosecondsStringInContext(ELVars variables, Double nowNanosecondsString) {
      Utils.checkNotNull(variables, "variables");
      variables.addContextVariable(FUNCTION_NOW_NANOSECONDS_STRING_VARIABLE, nowNanosecondsString);
   }

   @ElFunction(
      prefix = "timestamp",
      name = "extractStringFromDate",
      description = "Formats a Date into an String, based on a date/time format specification."
   )
   public static String extractStringFromDate(@ElParam("date") Date date, @ElParam("format") String format) throws ExecutionException {
      if (date != null && !StringUtils.isBlank(format)) {
         DateTimeFormatter formatter = (DateTimeFormatter)dateTimeFormatterCache.get(new ImmutablePair(format, TimeNowEL.ResolverStyleProvider.OMITTED));
         return formatter.format(date.toInstant());
      } else {
         return "";
      }
   }

   @ElFunction(
      prefix = "timestamp",
      name = "extractStringFromDateWithResolver",
      description = "Formats a Date into an String, based on a date/time format specification and a resolver."
   )
   public static String extractStringFromDateWithResolver(@ElParam("date") Date date, @ElParam("format") String format, @ElParam("resolver") ResolverStyleProvider resolver) throws ExecutionException {
      if (date != null && !StringUtils.isBlank(format)) {
         DateTimeFormatter formatter = (DateTimeFormatter)dateTimeFormatterCache.get(new ImmutablePair(format, resolver));
         return formatter.format(date.toInstant());
      } else {
         return "";
      }
   }

   @ElFunction(
      prefix = "timestamp",
      name = "extractStringFromDateAndZone",
      description = "Formats a Date into an String, based on a date/time format specification and a time zone."
   )
   public static String extractStringFromDateAndZone(@ElParam("date") Date date, @ElParam("zone") String zone, @ElParam("format") String format) throws ExecutionException {
      if (date != null && !StringUtils.isBlank(format) && !StringUtils.isBlank(zone)) {
         TimeZone timeZone = TimeZone.getTimeZone(zone);
         if ("GMT".equals(timeZone.getID()) && !"GMT".equals(zone)) {
            return "";
         } else {
            DateTimeFormatter formatter = (DateTimeFormatter)zonedDateTimeFormatterCache.get(new ImmutableTriple(format, TimeNowEL.ResolverStyleProvider.OMITTED, timeZone.toZoneId()));
            return formatter.format(date.toInstant());
         }
      } else {
         return "";
      }
   }

   @ElFunction(
      prefix = "timestamp",
      name = "extractStringFromDateAndZoneWithResolver",
      description = "Formats a Date into an String, based on a date/time format specification and a time zone."
   )
   public static String extractStringFromDateAndZoneWithResolver(@ElParam("date") Date date, @ElParam("zone") String zone, @ElParam("format") String format, @ElParam("resolver") ResolverStyleProvider resolver) throws ExecutionException {
      if (date != null && !StringUtils.isBlank(format) && !StringUtils.isBlank(zone)) {
         TimeZone timeZone = TimeZone.getTimeZone(zone);
         if ("GMT".equals(timeZone.getID()) && !"GMT".equals(zone)) {
            return "";
         } else {
            DateTimeFormatter formatter = (DateTimeFormatter)zonedDateTimeFormatterCache.get(new ImmutableTriple(format, resolver, timeZone.toZoneId()));
            return formatter.format(date.toInstant());
         }
      } else {
         return "";
      }
   }

   @ElFunction(
      prefix = "timestamp",
      name = "extractLongFromDate",
      description = "Formats a Date into a Long, based on an date/time format specification."
   )
   public static Long extractLongFromDate(@ElParam("date") Date date, @ElParam("format") String format) throws ExecutionException {
      if (date != null && !StringUtils.isBlank(format)) {
         DateTimeFormatter formatter = (DateTimeFormatter)dateTimeFormatterCache.get(new ImmutablePair(format, TimeNowEL.ResolverStyleProvider.OMITTED));
         return Long.parseLong(formatter.format(date.toInstant()).replaceAll("[^0-9]", ""));
      } else {
         return 0L;
      }
   }

   @ElFunction(
      prefix = "timestamp",
      name = "extractLongFromDateWithResolver",
      description = "Formats a Date into a Long, based on an date/time format specification."
   )
   public static Long extractLongFromDateWithResolver(@ElParam("date") Date date, @ElParam("format") String format, @ElParam("resolver") ResolverStyleProvider resolver) throws ExecutionException {
      if (date != null && !StringUtils.isBlank(format)) {
         DateTimeFormatter formatter = (DateTimeFormatter)dateTimeFormatterCache.get(new ImmutablePair(format, resolver));
         return Long.parseLong(formatter.format(date.toInstant()).replaceAll("[^0-9]", ""));
      } else {
         return 0L;
      }
   }

   @ElFunction(
      prefix = "timestamp",
      name = "createDateFromString",
      description = "Converts an String into a Date based on a date/time format specification."
   )
   public static Date createDateFromString(@ElParam("date") String date, @ElParam("format") String format) throws ExecutionException {
      if (!StringUtils.isBlank(date) && !StringUtils.isBlank(format)) {
         DateTimeFormatter formatter = (DateTimeFormatter)dateTimeFormatterCache.get(new ImmutablePair(format, TimeNowEL.ResolverStyleProvider.OMITTED));
         return Date.from(LocalDateTime.parse(date, formatter).atZone(ZoneId.systemDefault()).toInstant());
      } else {
         return null;
      }
   }

   @ElFunction(
      prefix = "timestamp",
      name = "createDateFromStringWithResolver",
      description = "Converts an String into a Date based on a date/time format specification."
   )
   public static Date createDateFromStringWithResolver(@ElParam("date") String date, @ElParam("format") String format, @ElParam("resolver") ResolverStyleProvider resolver) throws ExecutionException {
      if (!StringUtils.isBlank(date) && !StringUtils.isBlank(format)) {
         DateTimeFormatter formatter = (DateTimeFormatter)dateTimeFormatterCache.get(new ImmutablePair(format, resolver));
         return Date.from(LocalDateTime.parse(date, formatter).atZone(ZoneId.systemDefault()).toInstant());
      } else {
         return null;
      }
   }

   @ElFunction(
      prefix = "timestamp",
      name = "createDateFromStringAndZone",
      description = "Converts an String into a Date based on a date/time format specification and a time zone."
   )
   public static Date createDateFromStringAndZone(@ElParam("date") String date, @ElParam("zone") String zone, @ElParam("format") String format) throws ExecutionException {
      if (!StringUtils.isBlank(date) && !StringUtils.isBlank(format) && !StringUtils.isBlank(zone)) {
         TimeZone timeZone = TimeZone.getTimeZone(zone);
         if ("GMT".equals(timeZone.getID()) && !"GMT".equals(zone)) {
            return null;
         } else {
            DateTimeFormatter formatter = (DateTimeFormatter)zonedDateTimeFormatterCache.get(new ImmutableTriple(format, TimeNowEL.ResolverStyleProvider.OMITTED, timeZone.toZoneId()));
            return new Date(Instant.from(formatter.parse(date)).toEpochMilli());
         }
      } else {
         return null;
      }
   }

   @ElFunction(
      prefix = "timestamp",
      name = "createDateFromStringAndZoneWithResolver",
      description = "Converts an String into a Date based on a date/time format specification and a time zone."
   )
   public static Date createDateFromStringAndZoneWithResolver(@ElParam("date") String date, @ElParam("zone") String zone, @ElParam("format") String format, @ElParam("resolver") ResolverStyleProvider resolver) throws ExecutionException {
      if (!StringUtils.isBlank(date) && !StringUtils.isBlank(format) && !StringUtils.isBlank(zone)) {
         TimeZone timeZone = TimeZone.getTimeZone(zone);
         if ("GMT".equals(timeZone.getID()) && !"GMT".equals(zone)) {
            return null;
         } else {
            DateTimeFormatter formatter = (DateTimeFormatter)zonedDateTimeFormatterCache.get(new ImmutableTriple(format, resolver, timeZone.toZoneId()));
            return new Date(Instant.from(formatter.parse(date)).toEpochMilli());
         }
      } else {
         return null;
      }
   }

   static {
      lenient = TimeNowEL.ResolverStyleProvider.LENIENT;
      smart = TimeNowEL.ResolverStyleProvider.SMART;
      strict = TimeNowEL.ResolverStyleProvider.STRICT;
      LOG = LoggerFactory.getLogger(TimeNowEL.class);
      FUNCTION_NOW_DATE_VARIABLE = toContext("nowDate");
      FUNCTION_NOW_LOCAL_VARIABLE = toContext("nowLocal");
      FUNCTION_NOW_ZONED_VARIABLE = toContext("nowZoned");
      FUNCTION_NOW_MILLISECONDS_VARIABLE = toContext("nowMilliseconds");
      FUNCTION_NOW_MILLISECONDS_STRING_VARIABLE = toContext("nowMillisecondsString");
      FUNCTION_NOW_NANOSECONDS_VARIABLE = toContext("nowNanoseconds");
      FUNCTION_NOW_NANOSECONDS_STRING_VARIABLE = toContext("nowNanosecondsString");
      FUNCTION_EXTRACT_STRING_FROM_DATE_VARIABLE = toContext("extractStringFromDate");
      FUNCTION_EXTRACT_STRING_FROM_DATE_WITH_RESOLVER_VARIABLE = toContext("extractStringFromDateWithResolver");
      FUNCTION_EXTRACT_STRING_FROM_DATE_AND_ZONE_VARIABLE = toContext("extractStringFromDateAndZone");
      FUNCTION_EXTRACT_STRING_FROM_DATE_AND_ZONE_WITH_RESOLVER_VARIABLE_ = toContext("extractStringFromDateAndZoneWithResolver");
      FUNCTION_EXTRACT_LONG_FROM_DATE_VARIABLE = toContext("extractLongFromDate");
      FUNCTION_EXTRACT_LONG_FROM_DATE_WITH_RESOLVER_VARIABLE = toContext("extractLongFromDateWithResolver");
      FUNCTION_CREATE_DATE_FROM_STRING_VARIABLE = toContext("createDateFromString");
      FUNCTION_CREATE_DATE_FROM_STRING_WITH_RESOLVER_VARIABLE = toContext("createDateFromStringWithResolver");
      FUNCTION_CREATE_DATE_FROM_STRING_AND_ZONE_VARIABLE = toContext("createDateFromStringAndZone");
      FUNCTION_CREATE_DATE_FROM_STRING_AND_ZONE_WITH_RESOLVER_VARIABLE = toContext("createDateFromStringAndZoneWithResolver");
      dateTimeFormatterCache = buildDateTimeFormatterCache();
      zonedDateTimeFormatterCache = buildZonedDateTimeFormatterCache();
   }

   public static enum ResolverStyleProvider {
      LENIENT("lenient", ResolverStyle.LENIENT),
      OMITTED("omitted", null),
      SMART("smart", ResolverStyle.SMART),
      STRICT("strict", ResolverStyle.STRICT);

      public final String name;
      public final ResolverStyle style;

      private ResolverStyleProvider(String name, ResolverStyle style) {
         this.name = name;
         this.style = style;
      }

      public static Optional seek(String name) {
         return Arrays.stream(values()).filter((resolverStyleProvider) -> {
            return resolverStyleProvider.name.equals(name);
         }).findFirst();
      }

      // $FF: synthetic method
      private static ResolverStyleProvider[] $values() {
         return new ResolverStyleProvider[]{LENIENT, OMITTED, SMART, STRICT};
      }
   }

   private static class ResolverStyleName {
      public static final String LENIENT = "lenient";
      public static final String OMITTED = "omitted";
      public static final String SMART = "smart";
      public static final String STRICT = "strict";
   }
}
