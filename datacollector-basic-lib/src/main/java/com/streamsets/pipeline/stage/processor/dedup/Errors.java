package com.streamsets.pipeline.stage.processor.dedup;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   DEDUP_00("Maximum record count must be greater than zero, it is '{}'"),
   DEDUP_01("Time window must be zero (disabled) or greater than zero, it is '{}'"),
   DEDUP_02("Specify at least one field for comparison"),
   DEDUP_03("The estimated required memory for '{}' records is '{}'. The current maximum heap is '{}'. The required memory must not exceed the maximum heap."),
   DEDUP_04("Error processing record. Reason: {}");

   private final String msg;

   private Errors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static Errors[] $values() {
      return new Errors[]{DEDUP_00, DEDUP_01, DEDUP_02, DEDUP_03, DEDUP_04};
   }
}
