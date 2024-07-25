package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.runner.StageOutput;
import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.impl.ErrorMessage;

import java.util.List;
import java.util.Map;

public class StageOutputJson {
   private final StageOutput stageOutput;

   @JsonCreator
   public StageOutputJson(
           @JsonProperty("instanceName") String instanceName,
           @JsonProperty("output") Map<String, List<RecordJson>> output,
           @JsonProperty("errorRecords") List<RecordJson> errorRecordJsons,
           @JsonProperty("stageErrors") List<ErrorMessageJson> stageErrors,
           @JsonProperty("eventRecords") List<RecordJson> eventRecords) {
      this.stageOutput = new StageOutput(instanceName, BeanHelper.unwrapRecordsMap(output), BeanHelper.unwrapRecords(errorRecordJsons), BeanHelper.unwrapErrorMessages(stageErrors), BeanHelper.unwrapRecords(eventRecords));
   }

   public StageOutputJson(StageOutput stageOutput) {
      this.stageOutput = stageOutput;
   }

   public String getInstanceName() {
      return this.stageOutput.getInstanceName();
   }

   public Map<String, List<RecordJson>> getOutput() {
      return BeanHelper.wrapRecordsMap(this.stageOutput.getOutput());
   }

   public List<RecordJson> getErrorRecords() {
      return BeanHelper.wrapRecords(this.stageOutput.getErrorRecords());
   }

   public List<ErrorMessageJson> getStageErrors() {
      return BeanHelper.wrapErrorMessages(this.stageOutput.getStageErrors());
   }

   public List<RecordJson> getEventRecords() {
      return BeanHelper.wrapRecords(this.stageOutput.getEventRecords());
   }

   @JsonIgnore
   public StageOutput getStageOutput() {
      return this.stageOutput;
   }
}
