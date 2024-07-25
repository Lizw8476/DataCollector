package com.streamsets.pipeline.lib.el;

public enum IntervalType {
   YEAR,
   QUARTER,
   MONTH,
   DAY_OF_YEAR,
   DAY,
   WEEK,
   WEEKDAY,
   HOUR,
   MINUTE,
   SECOND,
   MILLISECOND;

   // $FF: synthetic method
   private static IntervalType[] $values() {
      return new IntervalType[]{YEAR, QUARTER, MONTH, DAY_OF_YEAR, DAY, WEEK, WEEKDAY, HOUR, MINUTE, SECOND, MILLISECOND};
   }
}
