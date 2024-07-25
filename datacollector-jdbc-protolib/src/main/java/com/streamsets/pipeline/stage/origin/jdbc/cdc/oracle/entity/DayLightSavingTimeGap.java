package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity;

import java.time.LocalDateTime;
import java.time.zone.ZoneOffsetTransition;

public class DayLightSavingTimeGap {
   private final ZoneOffsetTransition transition;
   private final LocalDateTimeWindow officialRange;
   private final LocalDateTimeWindow shiftedRange;

   public DayLightSavingTimeGap(ZoneOffsetTransition transition) {
      this.transition = transition;
      LocalDateTime left = this.transition.getDateTimeBefore().isBefore(this.transition.getDateTimeAfter()) ? this.transition.getDateTimeBefore() : this.transition.getDateTimeAfter();
      LocalDateTime right = this.transition.getDateTimeAfter().isAfter(this.transition.getDateTimeBefore()) ? this.transition.getDateTimeAfter() : this.transition.getDateTimeBefore();
      this.officialRange = new LocalDateTimeWindow(left, right);
      left = left.minusSeconds(900L);
      right = right.plusSeconds(900L);
      this.shiftedRange = new LocalDateTimeWindow(left, right);
   }

   public ZoneOffsetTransition getTransition() {
      return this.transition;
   }

   public LocalDateTimeWindow getOfficialRange() {
      return this.officialRange;
   }

   public LocalDateTimeWindow getShiftedRange() {
      return this.shiftedRange;
   }

   public String toString() {
      return "transition" + '=' + '\'' + this.getTransition() + '\'' + ',' + "officialRange" + '=' + '\'' + this.getOfficialRange().toString() + '\'' + ',' + "shiftedRange" + '=' + '\'' + this.getShiftedRange().toString() + '\'';
   }
}
