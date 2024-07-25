package com.streamsets.pipeline.stage.executor.databricks;

import com.streamsets.pipeline.api.ErrorCode;

public enum Errors implements ErrorCode {
   DATABRICKS_01("Job with ID: '{}' does not exist"),
   DATABRICKS_02("Base URL is invalid"),
   DATABRICKS_03("Error while requesting job listing"),
   DATABRICKS_04("Incorrect job type for job ID: '{}'. Expected: '{}', found: '{}'"),
   DATABRICKS_05("Invalid credentials"),
   DATABRICKS_06("Running Job with ID: '{}' failed with error: '{}'");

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
      return new Errors[]{DATABRICKS_01, DATABRICKS_02, DATABRICKS_03, DATABRICKS_04, DATABRICKS_05, DATABRICKS_06};
   }
}
