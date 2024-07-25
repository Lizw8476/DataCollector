package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

public final class OracleCDCHelper {
   public static final String ORACLE_DATE_TIME_FORMAT = "YYYY-MM-DD HH24:MI:SS";
   public static final String ORACLE_DATE_TIME_FORMATTER = "'YYYY-MM-DD HH24:MI:SS'";
   public static final String ORACLE_TO_CHAR_FUNCTION = "TO_CHAR(%s, 'YYYY-MM-DD HH24:MI:SS')";
   public static final String JAVA_DATE_TIME_FORMAT = "yyyy-MM-dd HH:mm:ss";
   public static final DateTimeFormatter JAVA_DATE_TIME_FORMATTER;

   public static LocalDateTime toLocalDateTime(String timestamp) {
      return timestamp == null ? null : LocalDateTime.parse(timestamp, JAVA_DATE_TIME_FORMATTER).truncatedTo(ChronoUnit.SECONDS);
   }

   public static String toCharFunction(String timestamp) {
      return String.format("TO_CHAR(%s, 'YYYY-MM-DD HH24:MI:SS')", timestamp);
   }

   static {
      JAVA_DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.ENGLISH);
   }
}
