package com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic;

import com.streamsets.pipeline.lib.mongodb.atlas.bson.BsonConstants;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeParseException;
import java.util.Date;

public class DateTimeHelper {
   public static LocalDateTime toLocalDateTime(String datetime) throws IllegalArgumentException {
      try {
         LocalDateTime localDateTime = LocalDateTime.parse(datetime, BsonConstants.DATE_FORMATTER);
         return localDateTime;
      } catch (DateTimeParseException var3) {
         throw new IllegalArgumentException(String.format("Unable to parse date from String value %s. It should be in format %s", datetime, "yyyy-MM-dd HH:mm:ss"));
      }
   }

   public static String toFormattedString(LocalDateTime localDateTime) {
      return localDateTime.format(BsonConstants.DATE_FORMATTER);
   }

   public static Date toDate(String datetime) throws IllegalArgumentException {
      return Date.from(toLocalDateTime(datetime).atZone(ZoneId.systemDefault()).toInstant());
   }

   public static Date toDate(ZonedDateTime zonedDateTime) {
      return toDate(toFormattedString(zonedDateTime));
   }

   public static String toFormattedString(ZonedDateTime zonedDateTime) {
      return zonedDateTime.withZoneSameInstant(ZoneId.of("UTC")).format(BsonConstants.DATE_FORMATTER);
   }

   public static String toFormattedString(Date date) {
      LocalDateTime ldt = LocalDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault());
      return ldt.format(BsonConstants.DATE_FORMATTER);
   }
}
