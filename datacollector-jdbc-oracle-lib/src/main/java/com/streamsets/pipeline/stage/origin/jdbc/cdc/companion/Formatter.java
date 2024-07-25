package com.streamsets.pipeline.stage.origin.jdbc.cdc.companion;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.DurationUnit;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.apache.commons.lang3.StringUtils;
import org.joda.time.Interval;
import org.joda.time.Period;

public class Formatter {
   private static final String LocalDateTimeFormatTemplate = "yyyy-M-dd HH:mm:ss,SSS";
   private static final DateTimeFormatter LocalDateTimeFormat;

   public static String elapsed(LocalDateTime startLocalDateTime, LocalDateTime endLocalDateTime) {
      Date startDate = Date.from(startLocalDateTime.atZone(ZoneId.systemDefault()).toInstant());
      Date endDate = Date.from(endLocalDateTime.atZone(ZoneId.systemDefault()).toInstant());
      return elapsed(startDate, endDate);
   }

   public static String elapsed(Instant startInstant, Instant endInstant) {
      Date startDate = Date.from(startInstant.atZone(ZoneId.systemDefault()).toInstant());
      Date endDate = Date.from(endInstant.atZone(ZoneId.systemDefault()).toInstant());
      return elapsed(startDate, endDate);
   }

   public static String elapsed(Date startDate, Date endDate) {
      long startInstant = startDate.getTime();
      long endInstant = endDate.getTime();
      if (startInstant > endInstant) {
         endInstant += 3600000L;
      }

      if (startInstant > endInstant) {
         return "undefined";
      } else {
         Interval interval = new Interval(startInstant, endInstant);
         Period period = interval.toPeriod();
         return (String)Stream.of(DurationUnit.YEAR.of(period), DurationUnit.MONTH.of(period), DurationUnit.DAY.of(period), DurationUnit.HOUR.of(period), DurationUnit.MINUTE.of(period), DurationUnit.SECOND.of(period), DurationUnit.MILLISECOND.of(period)).filter((string) -> {
            return !StringUtils.isBlank(string);
         }).collect(Collectors.joining(" "));
      }
   }

   public static String formatBigDecimal(BigDecimal number) {
      return number == null ? "<null number>" : number.toPlainString();
   }

   public static String formatBigDecimal(Optional optional) {
      return optional == null ? "<null optional>" : (String)optional.map(Formatter::formatBigDecimal).orElse("<empty optional>");
   }

   public static String formatBigDecimal(AtomicReference reference) {
      return reference == null ? "<null reference>" : formatBigDecimal((BigDecimal)reference.get());
   }

   public static String formatLocalDateTime(LocalDateTime instant) {
      return instant == null ? "<null number>" : LocalDateTimeFormat.format(instant);
   }

   public static String formatLocalDateTime(Optional optional) {
      return optional == null ? "<null optional>" : (String)optional.map(Formatter::formatLocalDateTime).orElse("<empty optional>");
   }

   public static String formatLocalDateTime(AtomicReference reference) {
      return reference == null ? "<null reference>" : formatLocalDateTime((LocalDateTime)reference.get());
   }

   static {
      LocalDateTimeFormat = DateTimeFormatter.ofPattern("yyyy-M-dd HH:mm:ss,SSS", Locale.ENGLISH);
   }
}
