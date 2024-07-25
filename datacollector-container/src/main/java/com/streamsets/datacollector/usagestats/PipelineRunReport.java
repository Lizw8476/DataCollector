package com.streamsets.datacollector.usagestats;

import com.streamsets.datacollector.execution.metering.MeteringParametersImpl;
import java.util.Objects;

public class PipelineRunReport implements Cloneable {
   private String hashedId;
   private String pipelineId;
   private long startTime;
   private long runMillis;
   private long runnerCount;
   private String executionMode;
   private String finalState;
   private String jobId;
   private String jobActiveId;
   private String runId;
   private String userId;
   private long controlHubJobRunCount;
   private long batchTime;
   private long batchLocalIdleTime;
   private long batchRemoteIdleTime;
   private long inputRecordCount;
   private long outputRecordCount;
   private long errorRecordCount;

   public PipelineRunReport() {
   }

   public PipelineRunReport(String hashedId, String pipelineId, PipelineRunStats rs) {
      this.hashedId = hashedId;
      this.pipelineId = pipelineId;
      this.startTime = rs.getStartTime();
      this.runMillis = rs.getTimer().getAccumulatedTime();
      this.runnerCount = rs.getRunnerCount() > 0L ? rs.getRunnerCount() : 1L;
      this.executionMode = rs.getExecutionMode();
      this.finalState = rs.getFinalState();
      this.jobId = rs.getJobId();
      this.jobActiveId = rs.getJobActiveId();
      this.runId = rs.getRunId();
      this.userId = rs.getUserId();
      this.controlHubJobRunCount = rs.getControlHubJobRunCount();
      this.batchTime = rs.getBatchTime();
      this.batchLocalIdleTime = rs.getBatchLocalIdleTime();
      this.batchRemoteIdleTime = rs.getBatchRemoteIdleTime();
      this.inputRecordCount = rs.getInputRecordCount();
      this.outputRecordCount = rs.getOutputRecordCount();
      this.errorRecordCount = rs.getErrorRecordCount();
   }

   public String getHashedId() {
      return this.hashedId;
   }

   public PipelineRunReport setHashedId(String hashedId) {
      this.hashedId = hashedId;
      return this;
   }

   public long getStartTime() {
      return this.startTime;
   }

   public PipelineRunReport setStartTime(long startTime) {
      this.startTime = startTime;
      return this;
   }

   public long getRunMillis() {
      return this.runMillis;
   }

   public PipelineRunReport setRunMillis(long runMillis) {
      this.runMillis = runMillis;
      return this;
   }

   public long getRunnerCount() {
      return this.runnerCount;
   }

   public PipelineRunReport setRunnerCount(long runnerCount) {
      this.runnerCount = runnerCount;
      return this;
   }

   public String getExecutionMode() {
      return this.executionMode;
   }

   public PipelineRunReport setExecutionMode(String executionMode) {
      this.executionMode = executionMode;
      return this;
   }

   public String getFinalState() {
      return this.finalState;
   }

   public PipelineRunReport setFinalState(String finalState) {
      this.finalState = finalState;
      return this;
   }

   public String getJobId() {
      return this.jobId;
   }

   public PipelineRunReport setJobId(String jobId) {
      this.jobId = jobId;
      return this;
   }

   public String getJobActiveId() {
      return this.jobActiveId;
   }

   public PipelineRunReport setJobActiveId(String jobActiveId) {
      this.jobActiveId = jobActiveId;
      return this;
   }

   public String getRunId() {
      return this.runId;
   }

   public PipelineRunReport setRunId(String runId) {
      this.runId = runId;
      return this;
   }

   public String getUserId() {
      return this.userId;
   }

   public PipelineRunReport setUserId(String userId) {
      this.userId = userId;
      return this;
   }

   public String getPipelineId() {
      return this.pipelineId;
   }

   public PipelineRunReport setPipelineId(String pipelineId) {
      this.pipelineId = pipelineId;
      return this;
   }

   public long getControlHubJobRunCount() {
      return this.controlHubJobRunCount;
   }

   public void setControlHubJobRunCount(long controlHubJobRunCount) {
      this.controlHubJobRunCount = controlHubJobRunCount;
   }

   public long getBatchTime() {
      return this.batchTime;
   }

   public PipelineRunReport setBatchTime(long batchTime) {
      this.batchTime = batchTime;
      return this;
   }

   public long getBatchLocalIdleTime() {
      return this.batchLocalIdleTime;
   }

   public PipelineRunReport setBatchLocalIdleTime(long batchLocalIdleTime) {
      this.batchLocalIdleTime = batchLocalIdleTime;
      return this;
   }

   public long getBatchRemoteIdleTime() {
      return this.batchRemoteIdleTime;
   }

   public PipelineRunReport setBatchRemoteIdleTime(long batchRemoteIdleTime) {
      this.batchRemoteIdleTime = batchRemoteIdleTime;
      return this;
   }

   public long getInputRecordCount() {
      return this.inputRecordCount;
   }

   public PipelineRunReport setInputRecordCount(long inputRecordCount) {
      this.inputRecordCount = inputRecordCount;
      return this;
   }

   public long getOutputRecordCount() {
      return this.outputRecordCount;
   }

   public PipelineRunReport setOutputRecordCount(long outputRecordCount) {
      this.outputRecordCount = outputRecordCount;
      return this;
   }

   public long getErrorRecordCount() {
      return this.errorRecordCount;
   }

   public PipelineRunReport setErrorRecordCount(long errorRecordCount) {
      this.errorRecordCount = errorRecordCount;
      return this;
   }

   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else if (o != null && this.getClass() == o.getClass()) {
         PipelineRunReport that = (PipelineRunReport)o;
         return this.startTime == that.startTime && this.runMillis == that.runMillis && this.runnerCount == that.runnerCount && Objects.equals(this.hashedId, that.hashedId) && Objects.equals(this.executionMode, that.executionMode) && Objects.equals(this.finalState, that.finalState) && Objects.equals(this.pipelineId, that.pipelineId) && Objects.equals(this.jobId, that.jobId) && Objects.equals(this.jobActiveId, that.jobActiveId) && Objects.equals(this.runId, that.runId) && Objects.equals(this.userId, that.userId) && Objects.equals(this.batchTime, that.batchTime) && Objects.equals(this.batchLocalIdleTime, that.batchLocalIdleTime) && Objects.equals(this.batchRemoteIdleTime, that.batchRemoteIdleTime) && Objects.equals(this.inputRecordCount, that.inputRecordCount) && Objects.equals(this.outputRecordCount, that.outputRecordCount) && Objects.equals(this.errorRecordCount, that.errorRecordCount);
      } else {
         return false;
      }
   }

   public int hashCode() {
      return Objects.hash(new Object[]{this.hashedId, this.startTime, this.runMillis, this.runnerCount, this.executionMode, this.finalState, this.pipelineId, this.jobId, this.jobActiveId, this.runId, this.userId});
   }

   public boolean equalsByJobActiveId(PipelineRunReport pipelineRunReport) {
      return this.jobActiveId.equals(pipelineRunReport.getJobActiveId());
   }

   public boolean equalsByJobHashId(PipelineRunReport pipelineRunReport) {
      return this.hashedId.equals(pipelineRunReport.getHashedId());
   }

   public boolean hasJobActiveId() {
      return !this.jobActiveId.equals(MeteringParametersImpl.EMPTY.getJobActiveId());
   }

   public boolean equalsByJobActiveIdOrHashId(PipelineRunReport pipelineRunReport) {
      return this.hasJobActiveId() && this.equalsByJobActiveId(pipelineRunReport) || !this.hasJobActiveId() && this.equalsByJobHashId(pipelineRunReport);
   }

   protected PipelineRunReport clone() {
      try {
         return (PipelineRunReport) super.clone();
      } catch (CloneNotSupportedException var2) {
         throw new RuntimeException("Cannot happen", var2);
      }
   }
}
