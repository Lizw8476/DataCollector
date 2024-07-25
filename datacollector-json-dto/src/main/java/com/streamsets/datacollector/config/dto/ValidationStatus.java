package com.streamsets.datacollector.config.dto;

public enum ValidationStatus {
   VALIDATING,
   VALID,
   INVALID,
   VALIDATION_ERROR,
   TIMED_OUT;

   // $FF: synthetic method
   private static ValidationStatus[] $values() {
      return new ValidationStatus[]{VALIDATING, VALID, INVALID, VALIDATION_ERROR, TIMED_OUT};
   }
}
