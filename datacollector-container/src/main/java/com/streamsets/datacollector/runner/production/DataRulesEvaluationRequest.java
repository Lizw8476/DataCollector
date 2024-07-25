package com.streamsets.datacollector.runner.production;

import java.util.Map;

public class DataRulesEvaluationRequest {
   private final Map snapshot;
   private final Map laneToRecordsSize;

   public DataRulesEvaluationRequest(Map snapshot, Map laneToRecordsSize) {
      this.snapshot = snapshot;
      this.laneToRecordsSize = laneToRecordsSize;
   }

   public Map getSnapshot() {
      return this.snapshot;
   }

   public Map getLaneToRecordsSize() {
      return this.laneToRecordsSize;
   }
}
