package com.streamsets.pipeline.stage.destination.remote;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   REMOTE_UPLOAD_01("Unable to connect to remote host: {} with given credentials. Please verify if the host is reachable, and the credentials are valid. Message: {}"),
   REMOTE_UPLOAD_02("File path '{}' already exists"),
   REMOTE_UPLOAD_03("Error happened when writing to file '{}'. Reason: {}"),
   REMOTE_UPLOAD_04("Data Format '{}' is not supported"),
   REMOTE_UPLOAD_05("File path '{}' does not exist"),
   REMOTE_UPLOAD_06("Specify a prefix for temporary files to ensure that output files are not used until fully written. Or, provide user consent for omitting prefixes for temporary files");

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
      return new Errors[]{REMOTE_UPLOAD_01, REMOTE_UPLOAD_02, REMOTE_UPLOAD_03, REMOTE_UPLOAD_04, REMOTE_UPLOAD_05, REMOTE_UPLOAD_06};
   }
}
