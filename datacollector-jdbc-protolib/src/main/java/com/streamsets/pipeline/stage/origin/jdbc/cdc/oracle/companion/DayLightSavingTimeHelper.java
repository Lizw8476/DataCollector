package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class DayLightSavingTimeHelper {
   public static final DecimalFormat numericFormat;
   public static final DateTimeFormatter timeFormat;
   public static final long SECOND_TO_MILLISECOND = 1000L;
   public static final long TIME_BORDER_SECONDS = 1L;
   public static final long TIME_CAUTION_SECONDS = 900L;
   public static final long TIME_BOUNDARY_SECONDS = 60L;

   static {
      numericFormat = new DecimalFormat("#,###", new DecimalFormatSymbols(Locale.ENGLISH));
      timeFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss,SSS", Locale.ENGLISH);
   }
}
