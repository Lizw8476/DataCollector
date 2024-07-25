package com.streamsets.pipeline.stage.processor.aggregation;

import com.streamsets.pipeline.api.Label;
import java.util.Calendar;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;

public enum TimeWindow implements Label {
   TW_5S("5 Seconds", 5, TimeUnit.SECONDS, null),
   TW_10S("10 Seconds", 10, TimeUnit.SECONDS, null),
   TW_30S("30 Seconds", 30, TimeUnit.SECONDS, null),
   TW_1M("1 Minute", 1, TimeUnit.MINUTES, TW_5S),
   TW_5M("5 Minutes", 5, TimeUnit.MINUTES, TW_5S),
   TW_10M("10 Minutes", 10, TimeUnit.MINUTES, TW_10S),
   TW_15M("15 Minutes", 15, TimeUnit.MINUTES, null),
   TW_20M("20 Minutes", 20, TimeUnit.MINUTES, null),
   TW_30M("30 Minutes", 30, TimeUnit.MINUTES, TW_30S),
   TW_1H("1 Hour", 1, TimeUnit.HOURS, TW_1M),
   TW_6H("6 Hours", 6, TimeUnit.HOURS, TW_5M),
   TW_8H("8 Hours", 8, TimeUnit.HOURS, null),
   TW_12H("12 Hours", 12, TimeUnit.HOURS, TW_10M),
   TW_1D("24 Hours", 24, TimeUnit.HOURS, TW_20M);

   private final String label;
   private final int interval;
   private final TimeUnit unit;
   private final TimeWindow microTimeWindow;

   private TimeWindow(String label, int interval, TimeUnit unit, TimeWindow microTimeWindow) {
      this.label = label;
      this.interval = interval;
      this.unit = unit;
      this.microTimeWindow = microTimeWindow;
   }

   public String getLabel() {
      return this.label;
   }

   public int getInterval() {
      return this.interval;
   }

   public long getIntervalInMillis() {
      return this.getUnit().toMillis((long)this.getInterval());
   }

   public TimeUnit getUnit() {
      return this.unit;
   }

   long getCurrentWindowCloseTimeMillis(TimeZone timeZone, long currentTime) {
      Calendar calendar = Calendar.getInstance(timeZone);
      calendar.setTimeInMillis(currentTime);
      switch (this.getUnit()) {
         case HOURS:
            int currentHour = calendar.get(11);
            calendar.set(11, 0);
            calendar.set(12, 0);
            calendar.set(13, 0);
            calendar.set(14, 0);
            int hourNextWindow = (currentHour / this.getInterval() + 1) * this.getInterval();
            calendar.set(11, hourNextWindow);
            break;
         case MINUTES:
            int currentMinute = calendar.get(12);
            calendar.set(12, 0);
            calendar.set(13, 0);
            calendar.set(14, 0);
            int minuteNextWindow = (currentMinute / this.getInterval() + 1) * this.getInterval();
            calendar.set(12, minuteNextWindow);
            break;
         case SECONDS:
            int currentSecond = calendar.get(13);
            calendar.set(13, 0);
            calendar.set(14, 0);
            int secondNextWindow = (currentSecond / this.getInterval() + 1) * this.getInterval();
            calendar.set(13, secondNextWindow);
            break;
         default:
            throw new RuntimeException("Shouldn't happen: " + this.getUnit());
      }

      return calendar.getTimeInMillis();
   }

   public TimeWindow getMicroTimeWindow() {
      return this.microTimeWindow;
   }

   public int getNumberOfMicroTimeWindows() {
      return this.microTimeWindow == null ? 0 : (int)(this.microTimeWindow.getUnit().convert((long)this.interval, this.unit) / (long)this.microTimeWindow.getInterval());
   }

   // $FF: synthetic method
   private static TimeWindow[] $values() {
      return new TimeWindow[]{TW_5S, TW_10S, TW_30S, TW_1M, TW_5M, TW_10M, TW_15M, TW_20M, TW_30M, TW_1H, TW_6H, TW_8H, TW_12H, TW_1D};
   }
}
