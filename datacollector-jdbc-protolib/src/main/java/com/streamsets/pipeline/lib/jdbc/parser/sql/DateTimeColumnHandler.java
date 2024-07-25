package com.streamsets.pipeline.lib.jdbc.parser.sql;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcUtil;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.Date;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DateTimeColumnHandler {
   public static final String DEFAULT_LOCAL_DATETIME_FORMAT = "yyyy-MM-dd HH:mm:ss[.SSSSSSSSS]";
   public static final String DEFAULT_ZONED_DATETIME_FORMAT = "yyyy-MM-dd HH:mm:ss[.SSSSSSSSS] VV";
   public static final String DEFAULT_DATETIME_FORMAT = "dd-MM-yyyy HH:mm:ss";
   private final Pattern toDatePattern;
   private final Pattern toTimestampPattern;
   private final Pattern toTimeStampTzPatternLocalTz;
   private final Pattern toTimeStampTzPatternTz;
   public final DateTimeFormatter dateFormatter;
   private final DateTimeFormatter localDtFormatter;
   private final DateTimeFormatter zonedDtFormatter;
   public static final String DATE_SESSION_FORMAT = "DD-MM-YYYY HH24:MI:SS";
   public static final String ZONED_DATETIME_SESSION_FORMAT = "YYYY-MM-DD HH24:MI:SS.FF TZH:TZM";
   public static final String TIMESTAMP_SESSION_FORMAT = "YYYY-MM-DD HH24:MI:SS.FF";
   private final ZoneId zoneId;
   private final boolean timestampAsString;

   public DateTimeColumnHandler(ZoneId zoneId, boolean timestampAsString) {
      this(zoneId, timestampAsString, "dd-MM-yyyy HH:mm:ss", "yyyy-MM-dd HH:mm:ss[.SSSSSSSSS]", "yyyy-MM-dd HH:mm:ss[.SSSSSSSSS] VV");
   }

   public DateTimeColumnHandler(ZoneId zoneId, boolean timestampAsString, String dateFormat, String localDateTimeFormat, String zonedDatetimeFormat) {
      this.toDatePattern = Pattern.compile("TO_DATE\\('(.*)',.*");
      this.toTimestampPattern = Pattern.compile("TO_TIMESTAMP\\('(.*[^\\.]).*'");
      this.toTimeStampTzPatternLocalTz = Pattern.compile("TO_TIMESTAMP_TZ\\('(.*[^\\.]).*'");
      this.toTimeStampTzPatternTz = Pattern.compile("TO_TIMESTAMP_TZ\\('(.*).*'");
      this.zoneId = zoneId;
      this.timestampAsString = timestampAsString;
      this.dateFormatter = (new DateTimeFormatterBuilder()).parseLenient().appendPattern(dateFormat).toFormatter();
      this.localDtFormatter = (new DateTimeFormatterBuilder()).parseLenient().appendPattern(localDateTimeFormat).toFormatter();
      this.zonedDtFormatter = (new DateTimeFormatterBuilder()).parseLenient().appendPattern(zonedDatetimeFormat).toFormatter();
   }

   public Field getDateTimeStampField(String column, String columnValue, int columnType) throws StageException {
      Field field = null;
      Field.Type type = null;
      if (columnType == 91) {
         type = Type.DATE;
      } else if (columnType == 92) {
         type = Type.TIME;
      } else {
         if (columnType != 93) {
            throw new StageException(JdbcErrors.JDBC_37, new Object[]{columnType, column});
         }

         type = Type.DATETIME;
      }

      if (columnValue == null) {
         field = Field.create(type, null);
      } else {
         Optional ts = matchDateTimeString(this.toTimestampPattern.matcher(columnValue));
         if (ts.isPresent()) {
            if (this.timestampAsString) {
               field = Field.create(Type.STRING, (String)ts.get());
            } else {
               Timestamp timestamp = Timestamp.valueOf((String)ts.get());
               field = Field.create(type, timestamp);
               JdbcUtil.setNanosecondsinAttribute(timestamp.getNanos(), field);
            }
         } else {
            Optional<String> dt = matchDateTimeString(this.toDatePattern.matcher(columnValue));
            if (dt.isPresent()) {
               if (this.timestampAsString) {
                  field = Field.create(Type.STRING, (String)dt.get());
               } else {
                  field = Field.create(type, (Date)dt.map((s) -> {
                     return Date.from(this.getDate(s).atZone(this.zoneId).toInstant());
                  }).orElse(null));
               }
            } else if (this.timestampAsString) {
               field = Field.create(Type.STRING, columnValue);
            } else {
               field = Field.create(type, Date.from(this.getDate(columnValue).atZone(this.zoneId).toInstant()));
            }
         }
      }

      return field;
   }

   public Field getTimestampWithTimezoneField(String columnValue) {
      Field field = null;
      if (columnValue == null) {
         if (this.timestampAsString) {
            field = Field.create(Type.STRING, null);
         } else {
            field = Field.createZonedDateTime(null);
         }
      } else {
         Matcher m = this.toTimeStampTzPatternTz.matcher(columnValue);
         if (m.find()) {
            if (this.timestampAsString) {
               field = Field.create(Type.STRING, m.group(1));
            } else {
               field = Field.createZonedDateTime(ZonedDateTime.parse(m.group(1), this.zonedDtFormatter));
            }
         } else if (this.timestampAsString) {
            field = Field.create(Type.STRING, columnValue);
         } else {
            field = Field.createZonedDateTime(ZonedDateTime.parse(columnValue, this.zonedDtFormatter));
         }
      }

      return field;
   }

   public Field getTimestampWithLocalTimezone(String columnValue) {
      Field field = null;
      if (columnValue == null) {
         if (this.timestampAsString) {
            field = Field.create(Type.STRING, null);
         } else {
            field = Field.createZonedDateTime(null);
         }
      } else {
         Matcher m = this.toTimeStampTzPatternLocalTz.matcher(columnValue);
         if (m.find()) {
            if (this.timestampAsString) {
               field = Field.create(Type.STRING, m.group(1));
            } else {
               field = Field.createZonedDateTime(ZonedDateTime.of(LocalDateTime.parse(m.group(1), this.localDtFormatter), this.zoneId));
            }
         } else {
            if (!this.timestampAsString) {
               return Field.createZonedDateTime(ZonedDateTime.of(LocalDateTime.parse(columnValue, this.localDtFormatter), this.zoneId));
            }

            field = Field.create(Type.STRING, columnValue);
         }
      }

      return field;
   }

   private static Optional matchDateTimeString(Matcher m) {
      return !m.find() ? Optional.empty() : Optional.of(m.group(1));
   }

   public LocalDateTime getDate(String s) {
      return LocalDateTime.parse(s, this.dateFormatter);
   }
}
