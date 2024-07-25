package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector;

import java.util.function.Function;
import org.joda.time.Period;

public enum DurationUnit {
   YEAR("year", Period::getYears),
   MONTH("month", Period::getMonths),
   DAY("day", Period::getDays),
   HOUR("hour", Period::getHours),
   MINUTE("minute", Period::getMinutes),
   SECOND("second", Period::getSeconds),
   MILLISECOND("millisecond", Period::getMillis);

   private static final String PLURAL = "s";
   private final String caption;
   private final Function item;

   private DurationUnit(String caption, Function item) {
      this.caption = caption;
      this.item = item;
   }

   public String of(Period period) {
      int time = (Integer)this.item.apply(period);
      return (time != 0 ? time + " " + this.caption : "") + (time > 1 ? "s" : "");
   }

   public String caption() {
      return this.caption;
   }

   // $FF: synthetic method
   private static DurationUnit[] $values() {
      return new DurationUnit[]{YEAR, MONTH, DAY, HOUR, MINUTE, SECOND, MILLISECOND};
   }
}
