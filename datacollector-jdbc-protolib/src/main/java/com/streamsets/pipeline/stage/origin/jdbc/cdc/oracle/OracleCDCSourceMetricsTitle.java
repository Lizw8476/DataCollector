package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle;

public enum OracleCDCSourceMetricsTitle {
   CURRENT_WINDOW_TITLE("Position A: Current Window"),
   CURRENT_OPERATION_TITLE("Position B: Current Statement"),
   LAST_ACCEPTED_OPERATION_TITLE("Position C: Last Accepted Statement"),
   PROCESSED_INPUT_TITLE("Summary A: Processed Input"),
   ANALYZED_OPERATIONS_TITLE("Summary B: Analyzed Statements"),
   ACCEPTED_OPERATIONS_TITLE("Summary C: Accepted Statements"),
   DISCARDED_OPERATIONS_TITLE("Summary D: Discarded Data Statements"),
   MEMORY_COUNTERS_TITLE("Summary E: Local Buffer Utilization"),
   ITERATIONS_TITLE("Summary F: Iterations"),
   REDOLOGS_TITLE("Work State A: RedoLog Archives");

   private final String name;

   private OracleCDCSourceMetricsTitle(String name) {
      this.name = name;
   }

   public String getName() {
      return this.name;
   }

   // $FF: synthetic method
   private static OracleCDCSourceMetricsTitle[] $values() {
      return new OracleCDCSourceMetricsTitle[]{CURRENT_WINDOW_TITLE, CURRENT_OPERATION_TITLE, LAST_ACCEPTED_OPERATION_TITLE, PROCESSED_INPUT_TITLE, ANALYZED_OPERATIONS_TITLE, ACCEPTED_OPERATIONS_TITLE, DISCARDED_OPERATIONS_TITLE, MEMORY_COUNTERS_TITLE, ITERATIONS_TITLE, REDOLOGS_TITLE};
   }
}
