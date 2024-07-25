package com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.summary;

public enum OracleCDCOriginSummaryTitle {
   STATUS_TITLE("Summary 01 - Status"),
   LATENCY_TITLE("Summary 02 - Latency"),
   TRAFFIC_TITLE("Summary 03 - Traffic"),
   PROGRESS_TITLE("Summary 04 - Progress"),
   INFO_TITLE("Summary 05 - Info"),
   LOGMINER_TITLE("Summary 06 - LogMiner"),
   LOADED_LOGS_TITLE("Summary 07 - Loaded Logs"),
   DELVER_ACTIVITY_TITLE("Summary 08 - Delver Activity"),
   READER_ACTIVITY_TITLE("Summary 09 - Reader Activity");

   private final String name;

   private OracleCDCOriginSummaryTitle(String name) {
      this.name = name;
   }

   public String getName() {
      return this.name;
   }

   // $FF: synthetic method
   private static OracleCDCOriginSummaryTitle[] $values() {
      return new OracleCDCOriginSummaryTitle[]{STATUS_TITLE, LATENCY_TITLE, TRAFFIC_TITLE, PROGRESS_TITLE, INFO_TITLE, LOGMINER_TITLE, LOADED_LOGS_TITLE, DELVER_ACTIVITY_TITLE, READER_ACTIVITY_TITLE};
   }
}
