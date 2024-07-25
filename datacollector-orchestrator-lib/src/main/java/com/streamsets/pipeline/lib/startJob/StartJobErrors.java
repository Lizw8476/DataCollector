package com.streamsets.pipeline.lib.startJob;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum StartJobErrors implements ErrorCode {
   START_JOB_01("Control Hub login failed, status code '{}': {}"),
   START_JOB_02("Reset failed for job ID: {}, status code '{}': {}"),
   START_JOB_03("Failed to start job for job ID: {}, status code '{}': {}"),
   START_JOB_04("Failed to start job template for job ID: {}, status code '{}': {}"),
   START_JOB_05("Failed to parse runtime parameters for job ID: {}, error: {}"),
   START_JOB_06("Configuration value is required for job ID, at index: {}"),
   START_JOB_08("Failed to start job: {}"),
   START_JOB_09("SCH API User Credentials not enabled"),
   START_JOB_10("Failed to fetch a job with the given job filtering criteria: {}"),
   START_JOB_11("Reset failed for job ID: {}: {}"),
   START_JOB_13("Start failed for job ID: {}: {}"),
   START_JOB_14("Start failed for job template ID: {}: {}"),
   START_JOB_15("Job initialization failed for job ID: {}: {}"),
   START_JOB_16("The target SCH version is too new to allow CONTAINS search modes. Use EQUALS or STARTS WITH instead."),
   START_JOB_17("The target SCH version is too old to support EQUALS and STARTS WITH search modes. Use CONTAINS modes instead."),
   START_JOB_18("No job matches the specified filtering criteria"),
   START_JOB_19("More than one job satisfies the specified filtering criteria. Filtering out: {}"),
   START_JOB_20("Number of jobs satisfying the specified filtering criteria is bigger than the maximum allowed: {} - {}"),
   START_JOB_21("The specified filtering criteria didn't produce a unique job. {} entries were found. Use job ID instead.");

   private final String msg;

   private StartJobErrors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static StartJobErrors[] $values() {
      return new StartJobErrors[]{START_JOB_01, START_JOB_02, START_JOB_03, START_JOB_04, START_JOB_05, START_JOB_06, START_JOB_08, START_JOB_09, START_JOB_10, START_JOB_11, START_JOB_13, START_JOB_14, START_JOB_15, START_JOB_16, START_JOB_17, START_JOB_18, START_JOB_19, START_JOB_20, START_JOB_21};
   }
}
