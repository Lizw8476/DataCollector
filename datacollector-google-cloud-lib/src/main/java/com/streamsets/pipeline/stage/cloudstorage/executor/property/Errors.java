package com.streamsets.pipeline.stage.cloudstorage.executor.property;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   GCSE_001("Invalid EL Expression: '{}'"),
   GCSE_002("Error building the service interface to Google Cloud Storage: '{}'"),
   GCSE_003("Error evaluating EL Expression '{}': {}"),
   GCSE_004("Unsupported task: '{}"),
   GCSE_005("Bucket name is or evaluates to empty: '{}'"),
   GCSE_006("Object name is or evaluates to empty: '{}'"),
   GCSE_007("Metadata name is or evaluates to empty: '{}'"),
   GCSE_008("Metadata value is or evaluates to empty: '{}'"),
   GCSE_009("Error running task '{}': {}"),
   GCSE_010("Empty metadata and Change Metadata task specified"),
   GCSE_011("Error creating GCS object: '{}' - [{}]"),
   GCSE_012("Error copying GCS object: '{}' to '{}' - [{}]"),
   GCSE_013("Error moving GCS object: '{}' to '{}' - [{}]"),
   GCSE_014("Error setting metadata to GCS object: '{}' - [{}]"),
   GCSE_015("Failure deleting GCS object: '{}'");

   private final String message;

   private Errors(String message) {
      this.message = message;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.message;
   }

   // $FF: synthetic method
   private static Errors[] $values() {
      return new Errors[]{GCSE_001, GCSE_002, GCSE_003, GCSE_004, GCSE_005, GCSE_006, GCSE_007, GCSE_008, GCSE_009, GCSE_010, GCSE_011, GCSE_012, GCSE_013, GCSE_014, GCSE_015};
   }
}
