package com.streamsets.pipeline.stage.executor.remote;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   REMOTE_LOCATION_EXECUTOR_01("Invalid Expression: {}"),
   REMOTE_LOCATION_EXECUTOR_02("File: {} does not exist at remote location"),
   REMOTE_LOCATION_EXECUTOR_03("Error when performing file action : {}. Error Message: {}"),
   REMOTE_LOCATION_EXECUTOR_04("File: {} already exists in new target directory");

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
      return new Errors[]{REMOTE_LOCATION_EXECUTOR_01, REMOTE_LOCATION_EXECUTOR_02, REMOTE_LOCATION_EXECUTOR_03, REMOTE_LOCATION_EXECUTOR_04};
   }
}
