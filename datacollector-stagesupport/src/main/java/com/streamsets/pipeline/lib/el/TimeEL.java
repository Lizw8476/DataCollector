package com.streamsets.pipeline.lib.el;

import com.streamsets.pipeline.api.ElConstant;
import com.streamsets.pipeline.api.ElFunction;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Calendar;

public class TimeEL {
   public static final String CALENDER_CONTEXT_VAR = "calender";
   @ElConstant(
      name = "HOURS",
      description = ""
   )
   public static final int HOURS = 3600;
   @ElConstant(
      name = "MINUTES",
      description = ""
   )
   public static final int MINUTES = 60;
   @ElConstant(
      name = "SECONDS",
      description = ""
   )
   public static final int SECONDS = 1;

   private TimeEL() {
   }

   public static void setCalendarInContext(ELVars variables, Calendar calendar) {
      Utils.checkNotNull(variables, "variables");
      variables.addContextVariable("calender", calendar);
   }

   @ElFunction(
      prefix = "",
      name = "YYYY",
      description = ""
   )
   public static String getYear() {
      Calendar calendar = (Calendar)ELEval.getVariablesInScope().getContextVariable("calender");
      return Utils.intToPaddedString(calendar.get(1), 4);
   }

   @ElFunction(
      prefix = "",
      name = "YY",
      description = ""
   )
   public static String getShortYear() {
      Calendar calendar = (Calendar)ELEval.getVariablesInScope().getContextVariable("calender");
      String year = Utils.intToPaddedString(calendar.get(1), 4);
      return year.substring(year.length() - 2);
   }

   @ElFunction(
      prefix = "",
      name = "MM",
      description = ""
   )
   public static String getMonth() {
      Calendar calendar = (Calendar)ELEval.getVariablesInScope().getContextVariable("calender");
      return Utils.intToPaddedString(calendar.get(2) + 1, 2);
   }

   @ElFunction(
      prefix = "",
      name = "DD",
      description = ""
   )
   public static String getDay() {
      Calendar calendar = (Calendar)ELEval.getVariablesInScope().getContextVariable("calender");
      return Utils.intToPaddedString(calendar.get(5), 2);
   }

   @ElFunction(
      prefix = "",
      name = "hh",
      description = ""
   )
   public static String getHour() {
      Calendar calendar = (Calendar)ELEval.getVariablesInScope().getContextVariable("calender");
      return Utils.intToPaddedString(calendar.get(11), 2);
   }

   @ElFunction(
      prefix = "",
      name = "mm",
      description = ""
   )
   public static String getMinute() {
      Calendar calendar = (Calendar)ELEval.getVariablesInScope().getContextVariable("calender");
      return Utils.intToPaddedString(calendar.get(12), 2);
   }

   @ElFunction(
      prefix = "",
      name = "ss",
      description = ""
   )
   public static String getSecond() {
      Calendar calendar = (Calendar)ELEval.getVariablesInScope().getContextVariable("calender");
      return Utils.intToPaddedString(calendar.get(13), 2);
   }

   @ElFunction(
      prefix = "",
      name = "SSS",
      description = ""
   )
   public static String getMilisecond() {
      Calendar calendar = (Calendar)ELEval.getVariablesInScope().getContextVariable("calender");
      return Utils.intToPaddedString(calendar.get(14), 3);
   }
}
