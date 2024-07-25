package com.streamsets.datacollector.config;

public enum ThresholdType {
   COUNT,
   PERCENTAGE;

   // $FF: synthetic method
   private static ThresholdType[] $values() {
      return new ThresholdType[]{COUNT, PERCENTAGE};
   }
}
