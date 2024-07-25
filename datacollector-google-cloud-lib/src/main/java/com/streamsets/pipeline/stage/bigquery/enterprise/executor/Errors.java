package com.streamsets.pipeline.stage.bigquery.enterprise.executor;

import com.streamsets.pipeline.api.ErrorCode;

public enum Errors implements ErrorCode {
   BIGQUERY_EXECUTOR_01("Error reading credentials file: {}"),
   BIGQUERY_EXECUTOR_02("Queries cannot be blank"),
   BIGQUERY_EXECUTOR_03("Query job execution error: '{}'"),
   BIGQUERY_EXECUTOR_04("Query job timeout exceeded."),
   BIGQUERY_EXECUTOR_05("Query job has been stopped and removed unexpectedly from BigQuery."),
   BIGQUERY_EXECUTOR_06("Can not wait for the job {} results anymore. An interruption happened."),
   BIGQUERY_EXECUTOR_07("Error borrowing BigQuery connection from the connection pool: {}");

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
      return new Errors[]{BIGQUERY_EXECUTOR_01, BIGQUERY_EXECUTOR_02, BIGQUERY_EXECUTOR_03, BIGQUERY_EXECUTOR_04, BIGQUERY_EXECUTOR_05, BIGQUERY_EXECUTOR_06, BIGQUERY_EXECUTOR_07};
   }
}
