package com.streamsets.pipeline.stage.executor.jdbc;

import com.streamsets.pipeline.api.ErrorCode;

public enum QueryExecErrors implements ErrorCode {
   JDBC_QUERY_EXECUTOR_002("Could not connect to the database", "Could not obtain a connection to communicate with the database", "Check the attached exception and previous errors in the log for more information."),
   JDBC_QUERY_EXECUTOR_003("Maximum Pool Size must be the same value as Minimum Idle Connections when Enable Parallel Queries is active.", "Maximum Pool Size must be the same value as Minimum Idle Connections when Enable Parallel Queries is active.", "Please consider setting both parameters with the same values or disabling parallel queries."),
   JDBC_QUERY_EXECUTOR_006("An unexpected error has occurred while waiting for the completion of the execution", "An unexpected error has occurred while waiting for the completion of the execution: {}", "Check the attached exception and previous errors in the log for more information."),
   JDBC_QUERY_EXECUTOR_007("At least one query must be provided");

   private final String humanReadableMessage;
   private final String technicalMessage;
   private final String remediationSteps;

   private QueryExecErrors(String message) {
      this(message, message, "");
   }

   private QueryExecErrors(String humanReadableMessage, String technicalMessage, String remediationSteps) {
      this.humanReadableMessage = humanReadableMessage;
      this.technicalMessage = technicalMessage;
      this.remediationSteps = remediationSteps;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.humanReadableMessage;
   }

   public String getTechnicalMessage() {
      return this.technicalMessage.isEmpty() ? this.humanReadableMessage : this.technicalMessage;
   }

   public String getRemediationSteps() {
      return this.remediationSteps;
   }

   // $FF: synthetic method
   private static QueryExecErrors[] $values() {
      return new QueryExecErrors[]{JDBC_QUERY_EXECUTOR_002, JDBC_QUERY_EXECUTOR_003, JDBC_QUERY_EXECUTOR_006, JDBC_QUERY_EXECUTOR_007};
   }
}
