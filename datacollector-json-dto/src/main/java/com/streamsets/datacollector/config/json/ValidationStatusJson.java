package com.streamsets.datacollector.config.json;

public enum ValidationStatusJson {
   VALIDATING,
   VALID,
   INVALID,
   VALIDATION_ERROR,
   TIMED_OUT;

   // $FF: synthetic method
   private static ValidationStatusJson[] $values() {
      return new ValidationStatusJson[]{VALIDATING, VALID, INVALID, VALIDATION_ERROR, TIMED_OUT};
   }
}
