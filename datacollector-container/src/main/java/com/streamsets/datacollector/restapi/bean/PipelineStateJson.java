package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.execution.PipelineState;
import com.streamsets.datacollector.execution.manager.PipelineStateImpl;
import java.util.Map;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class PipelineStateJson {
   private final PipelineState pipelineState;
   private boolean ignoreMetrics = false;

   @JsonCreator
   public PipelineStateJson(
           @JsonProperty("pipelineId") String pipelineId,
           @JsonProperty("rev") String rev,
           @JsonProperty("user") String user,
           @JsonProperty("status") StatusJson statusJson,
           @JsonProperty("message") String message,
           @JsonProperty("timeStamp") long timeStamp,
           @JsonProperty("attributes") Map<String, Object> attributes,
           @JsonProperty("executionMode") ExecutionModeJson executionModeJson,
           @JsonProperty("metrics") String metrics,
           @JsonProperty("retryAttempt") int retryAttempt,
           @JsonProperty("nextRetryTimeStamp") long nextRetryTimeStamp,
           @JsonProperty("name") String name) {
      if (pipelineId == null) {
         pipelineId = name;
      }

      this.pipelineState = new PipelineStateImpl(user, pipelineId, rev, BeanHelper.unwrapState(statusJson), message, timeStamp, attributes, BeanHelper.unwrapExecutionMode(executionModeJson), metrics, retryAttempt, nextRetryTimeStamp);
   }

   public PipelineStateJson(PipelineState pipelineState, boolean ignoreMetrics) {
      this.pipelineState = pipelineState;
      this.ignoreMetrics = ignoreMetrics;
   }

   public String getRev() {
      return this.pipelineState.getRev();
   }

   public String getUser() {
      return this.pipelineState.getUser();
   }

   public StatusJson getStatus() {
      return BeanHelper.wrapState(this.pipelineState.getStatus());
   }

   public String getMessage() {
      return this.pipelineState.getMessage();
   }

   public long getTimeStamp() {
      return this.pipelineState.getTimeStamp();
   }

   /** @deprecated */
   @Deprecated
   public String getName() {
      return this.pipelineState.getPipelineId();
   }

   public String getPipelineId() {
      return this.pipelineState.getPipelineId();
   }

   public Map<String, Object> getAttributes() {
      return this.pipelineState.getAttributes();
   }

   public ExecutionModeJson getExecutionMode() {
      return BeanHelper.wrapExecutionMode(this.pipelineState.getExecutionMode());
   }

   public String getMetrics() {
      return !this.ignoreMetrics ? this.pipelineState.getMetrics() : null;
   }

   public int getRetryAttempt() {
      return this.pipelineState.getRetryAttempt();
   }

   public long getNextRetryTimeStamp() {
      return this.pipelineState.getNextRetryTimeStamp();
   }

   @JsonIgnore
   public PipelineState getPipelineState() {
      return this.pipelineState;
   }
}
