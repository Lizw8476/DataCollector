package com.streamsets.pipeline.lib.el;

import com.streamsets.pipeline.lib.el.TimeNowEL.ResolverStyleProvider;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.ExecutionException;
import org.apache.commons.lang3.time.DateUtils;
import org.junit.Assert;
import org.junit.Test;

public class TestTimeNowEL {
   private static int getJavaVersion() {
      String version = System.getProperty("java.version");
      if (version.startsWith("1.")) {
         version = version.substring(2, 3);
      } else {
         int dot = version.indexOf(".");
         if (dot != -1) {
            version = version.substring(0, dot);
         }
      }

      return Integer.parseInt(version);
   }

   @Test
   public void testTimeToAmerica_New_York() {
      Assert.assertEquals("2017-01-13 10:09:06.987", TimeNowEL.extractStringFromDateTZ(new Date(1484320146987L), "America/New_York", "yyyy-MM-dd HH:mm:ss.SSS"));
   }

   @Test
   public void testTimeToGMT() {
      Assert.assertEquals("2017-01-13 15:09:06", TimeNowEL.extractStringFromDateTZ(new Date(1484320146987L), "GMT", "yyyy-MM-dd HH:mm:ss"));
   }

   @Test
   public void testTimeToGMT_0800() {
      Assert.assertEquals("2017-01-13 07:09:06 GMT-08:00", TimeNowEL.extractStringFromDateTZ(new Date(1484320146987L), "GMT-0800", "yyyy-MM-dd HH:mm:ss zzz"));
      Assert.assertEquals("2017-01-13 07:09:06 GMT-08:00", TimeNowEL.extractStringFromDateTZ(new Date(1484320146987L), "GMT-08:00", "yyyy-MM-dd HH:mm:ss zzz"));
   }

   @Test
   public void testTimeTo_0500() {
      Assert.assertEquals("", TimeNowEL.extractStringFromDateTZ(new Date(1484320146987L), "-05:00", "yyyy-MM-dd HH:mm:ss ZZZ"));
   }

   @Test
   public void testTimeTo_EDT() {
      Assert.assertEquals("", TimeNowEL.extractStringFromDateTZ(new Date(1484320146987L), "EDT", "yyyy-MM-dd HH:mm:ss ZZZ"));
   }

   @Test
   public void testTimeTo_EST() {
      Assert.assertEquals("2017-01-13 10:09:06 -0500", TimeNowEL.extractStringFromDateTZ(new Date(1484320146987L), "EST", "yyyy-MM-dd HH:mm:ss ZZZ"));
      Assert.assertEquals("2016-08-28 09:05:06 -0500", TimeNowEL.extractStringFromDateTZ(new Date(1472393106987L), "EST", "yyyy-MM-dd HH:mm:ss ZZZZZ"));
   }

   @Test
   public void testTimeTo_EST5EDT() {
      Assert.assertEquals("2017-01-13 10:09:06 Eastern Standard Time", TimeNowEL.extractStringFromDateTZ(new Date(1484320146987L), "EST5EDT", "yyyy-MM-dd HH:mm:ss zzzzz"));
      Assert.assertEquals("2016-08-28 10:05:06 Eastern Daylight Time", TimeNowEL.extractStringFromDateTZ(new Date(1472393106987L), "EST5EDT", "yyyy-MM-dd HH:mm:ss zzzzz"));
   }

   @Test
   public void testTimeTo_America_Los_Angeles() {
      Assert.assertEquals("2017-01-13 07:09:06 Pacific Standard Time", TimeNowEL.extractStringFromDateTZ(new Date(1484320146987L), "America/Los_Angeles", "yyyy-MM-dd HH:mm:ss zzzzz"));
      Assert.assertEquals("2016-08-28 07:05:06 Pacific Daylight Time", TimeNowEL.extractStringFromDateTZ(new Date(1472393106987L), "America/Los_Angeles", "yyyy-MM-dd HH:mm:ss zzzzz"));
   }

   @Test
   public void testTimeToAsiaRiyadh() {
      Assert.assertEquals("2017-01-13 18:09:06 +0300", TimeNowEL.extractStringFromDateTZ(new Date(1484320146987L), "Asia/Riyadh", "yyyy-MM-dd HH:mm:ss ZZZZZ"));
   }

   @Test
   public void testCreateDateFromStringTZ() {
      String in = "2016-07-14 11:23:45";
      String tz = "Pacific/Honolulu";
      String fmt = "yyyy-MM-dd HH:mm:ss";
      String fmt2 = "yyyy-MM-dd HH:mm:ss zzzz";
      Date dt = TimeNowEL.createDateFromStringTZ(in, tz, fmt);
      Assert.assertNotNull(dt);
      SimpleDateFormat formatter = new SimpleDateFormat(fmt2);
      TimeZone theZone = TimeZone.getTimeZone(tz);
      formatter.setTimeZone(theZone);
      if (getJavaVersion() >= 11) {
         Assert.assertEquals("2016-07-14 11:23:45 Hawaii-Aleutian Standard Time", formatter.format(dt));
      } else {
         Assert.assertEquals("2016-07-14 11:23:45 Hawaii Standard Time", formatter.format(dt));
      }

   }

   @Test
   public void testTimeZoneOffset() {
      long HOUR = 3600000L;
      long HALF = 1800000L;
      Assert.assertEquals(0L, TimeNowEL.timeZoneOffset("GMT"));
      Assert.assertEquals(-5L * HOUR, TimeNowEL.timeZoneOffset("GMT-05:00"));
      Assert.assertEquals(1L * HOUR, TimeNowEL.timeZoneOffset("GMT+01:00"));
      Assert.assertEquals(5L * HOUR + HALF, TimeNowEL.timeZoneOffset("IST"));
      Date july = new Date(118, 8, 1);
      Date february = new Date(118, 1, 1);
      Assert.assertEquals(-7L * HOUR, TimeNowEL.timeZoneOffset(july, "PST"));
      Assert.assertEquals(-8L * HOUR, TimeNowEL.timeZoneOffset(february, "PST"));
   }

   @Test
   public void testExtractNanosecondsFromString() {
      String timestampNanosWithoutMillis = "105000";
      String timestampWithoutNanosStr = "2005-02-08 14:00:00.100";
      String timestamp = "2005-02-08 14:00:00.100105000";
      Timestamp timestampWithoutNanos = Timestamp.valueOf(timestampWithoutNanosStr);
      String parsedTimestamp = TimeNowEL.extractNanosecondsFromString(timestamp);
      String[] timestampParts = parsedTimestamp.split("<n>");
      Assert.assertEquals(2L, (long)timestampParts.length);
      Assert.assertEquals(timestampNanosWithoutMillis, timestampParts[1]);
      Assert.assertEquals(timestampWithoutNanos.getTime(), Long.valueOf(timestampParts[0]));
      timestamp = "2005-02-08 14:00:00.100";
      parsedTimestamp = TimeNowEL.extractNanosecondsFromString(timestamp);
      timestampParts = parsedTimestamp.split("<n>");
      Assert.assertEquals(1L, (long)timestampParts.length);
      Assert.assertEquals(timestampWithoutNanos.getTime(), Long.valueOf(timestampParts[0]));
   }

   @Test
   public void testDateAdditionInYears() throws Exception {
      Date expectedYear = new Date(2014, 7, 25, 1, 0, 0);
      Date actualYear = TimeNowEL.dateAddition(IntervalType.YEAR, BigDecimal.valueOf(3L), new Date(2011, 7, 25, 1, 0, 0));
      Assert.assertEquals(expectedYear, actualYear);
   }

   @Test
   public void testDateAdditionInQuarter() throws Exception {
      Date expectedQuarter = new Date(2012, 4, 25, 1, 0, 0);
      Date actualQuarter = TimeNowEL.dateAddition(IntervalType.QUARTER, BigDecimal.valueOf(3L), new Date(2011, 7, 25, 1, 0, 0));
      Assert.assertEquals(expectedQuarter, actualQuarter);
   }

   @Test
   public void testDateAdditionInMonths() throws Exception {
      Date expectedMonth = new Date(2011, 10, 25, 1, 0, 0);
      Date actualMonth = TimeNowEL.dateAddition(IntervalType.MONTH, BigDecimal.valueOf(3L), new Date(2011, 7, 25, 1, 0, 0));
      Assert.assertEquals(expectedMonth, actualMonth);
   }

   @Test
   public void testDateAdditionInDays() throws Exception {
      Date expectedDay = new Date(2011, 10, 23, 0, 0, 0);
      Date actualDay = TimeNowEL.dateAddition(IntervalType.DAY, BigDecimal.valueOf(90L), new Date(2011, 7, 25, 0, 0, 0));
      Assert.assertEquals(expectedDay, actualDay);
   }

   @Test
   public void testDateAdditionInWeeks() throws Exception {
      Date expectedWeek = new Date(2011, 8, 22, 0, 0, 0);
      Date actualWeek = TimeNowEL.dateAddition(IntervalType.WEEK, BigDecimal.valueOf(4L), new Date(2011, 7, 25, 0, 0, 0));
      Assert.assertEquals(expectedWeek, actualWeek);
   }

   @Test
   public void testDateAdditionInHours() throws Exception {
      Date expectedHour = new Date(2011, 7, 25, 8, 0, 0);
      Date actualHour = TimeNowEL.dateAddition(IntervalType.HOUR, BigDecimal.valueOf(4L), new Date(2011, 7, 25, 4, 0, 0));
      Assert.assertEquals(expectedHour, actualHour);
   }

   @Test
   public void testDateAdditionInMinutes() throws Exception {
      Date expectedMinutes = new Date(2011, 7, 25, 5, 0, 0);
      Date actualMinutes = TimeNowEL.dateAddition(IntervalType.MINUTE, BigDecimal.valueOf(60L), new Date(2011, 7, 25, 4, 0, 0));
      Assert.assertEquals(expectedMinutes, actualMinutes);
   }

   @Test
   public void testDateAdditionInSeconds() throws Exception {
      Date expectedSeconds = new Date(2011, 7, 25, 4, 1, 0);
      Date actualSeconds = TimeNowEL.dateAddition(IntervalType.SECOND, BigDecimal.valueOf(60L), new Date(2011, 7, 25, 4, 0, 0));
      Assert.assertEquals(expectedSeconds, actualSeconds);
   }

   @Test
   public void testDateAdditionInMilliseconds() throws Exception {
      Date expectedMillis = DateUtils.setMilliseconds(new Date(2011, 7, 25, 0, 0, 0), 10);
      Date actualMillis = TimeNowEL.dateAddition(IntervalType.MILLISECOND, BigDecimal.valueOf(10L), new Date(2011, 7, 25, 0, 0, 0));
      Assert.assertEquals(expectedMillis, actualMillis);
   }

   @Test
   public void testDateDifferenceInYears() throws Exception {
      long expectedYearDiff = 3L;
      long actualYearDiff = TimeNowEL.dateDifference(IntervalType.YEAR, new Date(2014, 7, 25, 0, 0, 0), new Date(2011, 7, 25, 0, 0, 0));
      Assert.assertEquals(expectedYearDiff, actualYearDiff);
   }

   @Test
   public void testDateDifferenceInQuarter() throws Exception {
      long expectedQuarterDiff = 3L;
      long actualQuarterDiff = TimeNowEL.dateDifference(IntervalType.QUARTER, new Date(2012, 4, 25, 0, 0, 0), new Date(2011, 7, 25, 0, 0, 0));
      Assert.assertEquals(expectedQuarterDiff, actualQuarterDiff);
   }

   @Test
   public void testDateDifferenceInMonths() throws Exception {
      long expectedMonthDiff = 2L;
      long actualMonthDiff = TimeNowEL.dateDifference(IntervalType.MONTH, new Date(2011, 7, 25, 0, 0, 0), new Date(2011, 5, 25, 0, 0, 0));
      Assert.assertEquals(expectedMonthDiff, actualMonthDiff);
   }

   @Test
   public void testDateDifferenceInWeeks() throws Exception {
      long expectedWeekDiff = 13L;
      long actualWeekDiff = TimeNowEL.dateDifference(IntervalType.WEEK, new Date(2011, 10, 25, 0, 0, 0), new Date(2011, 7, 25, 0, 0, 0));
      Assert.assertEquals(expectedWeekDiff, actualWeekDiff);
   }

   @Test
   public void testDateDifferenceInDays() throws Exception {
      long expectedDayDiff = 10L;
      long actualDayDiff = TimeNowEL.dateDifference(IntervalType.DAY, new Date(2011, 7, 25, 0, 0, 0), new Date(2011, 7, 15, 0, 0, 0));
      Assert.assertEquals(expectedDayDiff, actualDayDiff);
   }

   @Test
   public void testDateDifferenceInHours() throws Exception {
      long expectedHourDiff = 1L;
      long actualHourDiff = TimeNowEL.dateDifference(IntervalType.HOUR, new Date(2011, 7, 25, 1, 0, 0), new Date(2011, 7, 25, 0, 0, 0));
      Assert.assertEquals(expectedHourDiff, actualHourDiff);
   }

   @Test
   public void testDateDifferenceInMinutes() throws Exception {
      long expectedMinuterDiff = 30L;
      long actualMinuteDiff = TimeNowEL.dateDifference(IntervalType.MINUTE, new Date(2011, 7, 25, 0, 30, 0), new Date(2011, 7, 25, 0, 0, 0));
      Assert.assertEquals(expectedMinuterDiff, actualMinuteDiff);
   }

   @Test
   public void testDateDifferenceInSeconds() throws Exception {
      long expectedSecondDiff = 1800L;
      long actualSecondDiff = TimeNowEL.dateDifference(IntervalType.SECOND, new Date(2011, 7, 25, 0, 30, 0), new Date(2011, 7, 25, 0, 0, 0));
      Assert.assertEquals(expectedSecondDiff, actualSecondDiff);
   }

   @Test
   public void testDateDifferenceInMilliseconds() throws Exception {
      long expectedMillisDiff = 10L;
      long actualMillisDiff = TimeNowEL.dateDifference(IntervalType.MILLISECOND, DateUtils.setMilliseconds(new Date(2011, 7, 25, 0, 0, 0), 20), DateUtils.setMilliseconds(new Date(2011, 7, 25, 0, 0, 0), 10));
      Assert.assertEquals(expectedMillisDiff, actualMillisDiff);
   }

   @Test
   public void testExtractDateFromStringInvalidDate() {
      String invalidDate = "2009-02-29 08:52:55";
      String dateFormat = "yyyy-MM-dd hh:mm:ss";
      Assert.assertThrows(ParseException.class, () -> {
         TimeNowEL.extractDateFromString(invalidDate, dateFormat);
      });
   }

   @Test
   public void testNew_TimeToAmerica_New_York() throws ExecutionException {
      Assert.assertEquals("2017-01-13 10:09:06.987", TimeNowEL.extractStringFromDateAndZone(new Date(1484320146987L), "America/New_York", "yyyy-MM-dd HH:mm:ss.SSS"));
   }

   @Test
   public void testNew_TimeToGMT() throws ExecutionException {
      Assert.assertEquals("2017-01-13 15:09:06", TimeNowEL.extractStringFromDateAndZone(new Date(1484320146987L), "GMT", "yyyy-MM-dd HH:mm:ss"));
   }

   @Test
   public void testNew_TimeToGMT_0800() throws ExecutionException {
      Assert.assertEquals("2017-01-13 07:09:06 GMT-08:00", TimeNowEL.extractStringFromDateAndZone(new Date(1484320146987L), "GMT-0800", "yyyy-MM-dd HH:mm:ss zzz"));
      Assert.assertEquals("2017-01-13 07:09:06 GMT-08:00", TimeNowEL.extractStringFromDateAndZone(new Date(1484320146987L), "GMT-08:00", "yyyy-MM-dd HH:mm:ss zzz"));
   }

   @Test
   public void testNew_TimeTo_0500() throws ExecutionException {
      Assert.assertEquals("", TimeNowEL.extractStringFromDateAndZone(new Date(1484320146987L), "-05:00", "yyyy-MM-dd HH:mm:ss ZZZ"));
   }

   @Test
   public void testNew_TimeTo_EDT() throws ExecutionException {
      Assert.assertEquals("", TimeNowEL.extractStringFromDateAndZone(new Date(1484320146987L), "EDT", "yyyy-MM-dd HH:mm:ss ZZZ"));
   }

   @Test
   public void testNew_TimeTo_EST() throws ExecutionException {
      Assert.assertEquals("2017-01-13 10:09:06 -0500", TimeNowEL.extractStringFromDateAndZone(new Date(1484320146987L), "EST", "yyyy-MM-dd HH:mm:ss ZZZ"));
      Assert.assertEquals("2016-08-28 09:05:06 -0500", TimeNowEL.extractStringFromDateTZ(new Date(1472393106987L), "EST", "yyyy-MM-dd HH:mm:ss ZZZZZ"));
   }

   @Test
   public void testNew_TimeTo_EST5EDT() throws ExecutionException {
      Assert.assertEquals("2017-01-13 10:09:06 Eastern Standard Time", TimeNowEL.extractStringFromDateAndZone(new Date(1484320146987L), "EST5EDT", "yyyy-MM-dd HH:mm:ss zzzz"));
      Assert.assertEquals("2016-08-28 10:05:06 Eastern Daylight Time", TimeNowEL.extractStringFromDateAndZone(new Date(1472393106987L), "EST5EDT", "yyyy-MM-dd HH:mm:ss zzzz"));
   }

   @Test
   public void testNew_TimeTo_America_Los_Angeles() throws ExecutionException {
      Assert.assertEquals("2017-01-13 07:09:06 Pacific Standard Time", TimeNowEL.extractStringFromDateAndZone(new Date(1484320146987L), "America/Los_Angeles", "yyyy-MM-dd HH:mm:ss zzzz"));
      Assert.assertEquals("2016-08-28 07:05:06 Pacific Daylight Time", TimeNowEL.extractStringFromDateAndZone(new Date(1472393106987L), "America/Los_Angeles", "yyyy-MM-dd HH:mm:ss zzzz"));
   }

   @Test
   public void testNew_TimeToAsiaRiyadh() throws ExecutionException {
      Assert.assertEquals("2017-01-13 18:09:06 +03:00", TimeNowEL.extractStringFromDateAndZone(new Date(1484320146987L), "Asia/Riyadh", "yyyy-MM-dd HH:mm:ss ZZZZZ"));
   }

   @Test
   public void testNew_CreateDateFromStringTZ() throws ExecutionException {
      String in = "2016-07-14 11:23:45";
      String tz = "Pacific/Honolulu";
      String fmt = "yyyy-MM-dd HH:mm:ss";
      String fmt2 = "yyyy-MM-dd HH:mm:ss zzzz";
      Date dt = TimeNowEL.createDateFromStringAndZone(in, tz, fmt);
      Assert.assertNotNull(dt);
      SimpleDateFormat formatter = new SimpleDateFormat(fmt2);
      TimeZone theZone = TimeZone.getTimeZone(tz);
      formatter.setTimeZone(theZone);
      if (getJavaVersion() >= 11) {
         Assert.assertEquals("2016-07-14 11:23:45 Hawaii-Aleutian Standard Time", formatter.format(dt));
      } else {
         Assert.assertEquals("2016-07-14 11:23:45 Hawaii Standard Time", formatter.format(dt));
      }

   }

   @Test
   public void testNew_CreateDateFromStringKODefault() throws ExecutionException {
      String dateValue = "2023-02-29 23:32:39";
      String dateFormat = "yyyy-MM-dd HH:mm:ss";
      Date date = TimeNowEL.createDateFromString(dateValue, dateFormat);
      TimeZone timeZone = TimeZone.getDefault();
      String zoneId = timeZone.getDisplayName(false, 0, Locale.US);
      Assert.assertEquals(date.toString(), "Tue Feb 28 23:32:39 " + zoneId + " 2023");
   }

   @Test
   public void testNew_CreateDateFromStringOKDefault() throws ExecutionException {
      String dateValue = "2023-02-28 23:32:39";
      String dateFormat = "yyyy-MM-dd HH:mm:ss";
      Date date = TimeNowEL.createDateFromString(dateValue, dateFormat);
      TimeZone timeZone = TimeZone.getDefault();
      String zoneId = timeZone.getDisplayName(false, 0, Locale.US);
      Assert.assertEquals(date.toString(), "Tue Feb 28 23:32:39 " + zoneId + " 2023");
   }

   @Test
   public void testNew_CreateDateFromStringKOLenient() throws ExecutionException {
      String dateValue = "2023-02-29 23:32:39";
      String dateFormat = "yyyy-MM-dd HH:mm:ss";
      Date date = TimeNowEL.createDateFromStringWithResolver(dateValue, dateFormat, ResolverStyleProvider.LENIENT);
      TimeZone timeZone = TimeZone.getDefault();
      String zoneId = timeZone.getDisplayName(false, 0, Locale.US);
      Assert.assertEquals(date.toString(), "Wed Mar 01 23:32:39 " + zoneId + " 2023");
   }

   @Test
   public void testNew_CreateDateFromStringOKLenient() throws ExecutionException {
      String dateValue = "2023-02-28 23:32:39";
      String dateFormat = "yyyy-MM-dd HH:mm:ss";
      Date date = TimeNowEL.createDateFromStringWithResolver(dateValue, dateFormat, ResolverStyleProvider.LENIENT);
      TimeZone timeZone = TimeZone.getDefault();
      String zoneId = timeZone.getDisplayName(false, 0, Locale.US);
      Assert.assertEquals(date.toString(), "Tue Feb 28 23:32:39 " + zoneId + " 2023");
   }
}
