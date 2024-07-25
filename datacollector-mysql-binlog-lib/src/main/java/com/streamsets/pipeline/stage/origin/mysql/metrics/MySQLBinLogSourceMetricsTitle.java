package com.streamsets.pipeline.stage.origin.mysql.metrics;

public enum MySQLBinLogSourceMetricsTitle {
   EVENTS_TOTAL_TITLE("Events - Total"),
   EVENTS_PARTIAL_TITLE("Events - Last 5 Minutes");

   private final String name;

   private MySQLBinLogSourceMetricsTitle(String name) {
      this.name = name;
   }

   public String getName() {
      return this.name;
   }

   // $FF: synthetic method
   private static MySQLBinLogSourceMetricsTitle[] $values() {
      return new MySQLBinLogSourceMetricsTitle[]{EVENTS_TOTAL_TITLE, EVENTS_PARTIAL_TITLE};
   }
}
