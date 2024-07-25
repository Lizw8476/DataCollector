package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.streamsets.datacollector.execution.runner.common.SampledRecord;

public class SampledRecordJson {
   private final SampledRecord sampledRecord;

   public SampledRecordJson(SampledRecord sampledRecord) {
      this.sampledRecord = sampledRecord;
   }

   public RecordJson getRecord() {
      return BeanHelper.wrapRecord(this.sampledRecord.getRecord());
   }

   public boolean isMatchedCondition() {
      return this.sampledRecord.isMatchedCondition();
   }

   @JsonIgnore
   public SampledRecord getSampledRecord() {
      return this.sampledRecord;
   }
}
