package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain;

import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum DayLightSavingTimeHaltReason {
   MINING_PAST_DST("Mining past DST before it is in the past"),
   MINING_FUTURE_DST("Mining future DST before it is in the past"),
   MINING_WINDOW_DST("Mining a window that overlaps a DST");

   private final String message;

   private DayLightSavingTimeHaltReason(String message) {
      this.message = message;
   }

   public String getMessage() {
      return this.message;
   }

   // $FF: synthetic method
   private static DayLightSavingTimeHaltReason[] $values() {
      return new DayLightSavingTimeHaltReason[]{MINING_PAST_DST, MINING_FUTURE_DST, MINING_WINDOW_DST};
   }
}
