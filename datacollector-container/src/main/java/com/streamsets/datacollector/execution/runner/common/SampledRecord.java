package com.streamsets.datacollector.execution.runner.common;

import com.streamsets.pipeline.api.Record;

public class SampledRecord {
   private final Record record;
   private final boolean matchedCondition;

   public SampledRecord(Record record, boolean matchedCondition) {
      this.record = record;
      this.matchedCondition = matchedCondition;
   }

   public Record getRecord() {
      return this.record;
   }

   public boolean isMatchedCondition() {
      return this.matchedCondition;
   }
}
