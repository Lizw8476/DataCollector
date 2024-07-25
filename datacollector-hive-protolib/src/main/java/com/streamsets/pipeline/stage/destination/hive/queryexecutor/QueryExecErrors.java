package com.streamsets.pipeline.stage.destination.hive.queryexecutor;

import com.streamsets.pipeline.api.ErrorCode;

public enum QueryExecErrors implements ErrorCode {
   QUERY_EXECUTOR_001("Failed to execute queries. Details : {}"),
   QUERY_EXECUTOR_002("Failed to evaluate queries. Reason: {} "),
   QUERY_EXECUTOR_003("Failed to process record. Reason: {} ");

   private final String msg;

   private QueryExecErrors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static QueryExecErrors[] $values() {
      return new QueryExecErrors[]{QUERY_EXECUTOR_001, QUERY_EXECUTOR_002, QUERY_EXECUTOR_003};
   }
}
