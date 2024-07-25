package com.streamsets.pipeline.stage.cloudstorage.lib;

import com.streamsets.pipeline.api.ErrorCode;

public enum Errors implements ErrorCode {
   GCS_00("An error occurred while processing the records from object: '{}' at offset: '{}'. Reason: {}"),
   GCS_01("Error validating permissions: '{}'"),
   GCS_02("Error writing record '{}'. Reason : {}"),
   GCS_03("File Path '{}' already exists"),
   GCS_04("Error evaluating EL. Reason {}"),
   GCS_05("Object Name Suffix contains '/' or starts with '.'"),
   GCS_06("Error handling failed for {}.Reason: {}"),
   GCS_07("Batch size greater than maximal batch size allowed in sdc.properties, maxBatchSize: {}"),
   GCS_08("Error happened when creating Output stream"),
   GCS_09("Error happened when writing to Output stream"),
   GCS_10("Error post processing {}. Reason: {}"),
   GCS_11("Error validating postprocessing options. If 'Whole File' data format is used, neither 'Delete' nor 'Archive -> Move into ...' can be used."),
   GCS_12("An error occurred while processing '{}'. Reason: {}"),
   GCS_13("Error obtaining credentials");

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
      return new Errors[]{GCS_00, GCS_01, GCS_02, GCS_03, GCS_04, GCS_05, GCS_06, GCS_07, GCS_08, GCS_09, GCS_10, GCS_11, GCS_12, GCS_13};
   }
}
