package com.streamsets.pipeline.stage.origin.remote;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   REMOTE_DOWNLOAD_01("Failed to process file '{}' at position '{}': {}"),
   REMOTE_DOWNLOAD_02("Failed to read data from file '{}' at position '{}' due to: {}"),
   REMOTE_DOWNLOAD_03("Failed to read data due to: {}"),
   REMOTE_DOWNLOAD_04("File Pattern cannot be empty"),
   REMOTE_DOWNLOAD_05("Invalid {} file pattern '{}': {}"),
   REMOTE_DOWNLOAD_06("Initial file '{}' is invalid: {}"),
   REMOTE_DOWNLOAD_07("Archive directory cannot be empty"),
   REMOTE_DOWNLOAD_08("Problem setting archive directory: {}"),
   REMOTE_DOWNLOAD_09("Batch size greater than maximal batch size allowed in sdc.properties, maxBatchSize: {}"),
   REMOTE_DOWNLOAD_10("Cannot read file {}");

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
      return new Errors[]{REMOTE_DOWNLOAD_01, REMOTE_DOWNLOAD_02, REMOTE_DOWNLOAD_03, REMOTE_DOWNLOAD_04, REMOTE_DOWNLOAD_05, REMOTE_DOWNLOAD_06, REMOTE_DOWNLOAD_07, REMOTE_DOWNLOAD_08, REMOTE_DOWNLOAD_09, REMOTE_DOWNLOAD_10};
   }
}
