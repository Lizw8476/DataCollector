package com.streamsets.datacollector.usagestats;

import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.execution.MeteringParameters;
import com.streamsets.datacollector.runner.Pipeline;
import java.util.concurrent.atomic.AtomicLong;

public class PipelineRunStats {
   private long startTime = -1L;
   private UsageTimer timer;
   private long runnerCount = -1L;
   private String executionMode;
   private String finalState;
   private String jobId;
   private String jobActiveId;
   private String runId;
   private String userId;
   private long controlHubJobRunCount;
   private final AtomicLong batchTime = new AtomicLong();
   private final AtomicLong batchLocalIdleTime = new AtomicLong();
   private final AtomicLong batchRemoteIdleTime = new AtomicLong();
   private final AtomicLong inputRecordCount = new AtomicLong();
   private final AtomicLong outputRecordCount = new AtomicLong();
   private final AtomicLong errorRecordCount = new AtomicLong();

   public long getStartTime() {
      return this.startTime;
   }

   public PipelineRunStats setStartTime(long startTime) {
      this.startTime = startTime;
      return this;
   }

   public UsageTimer getTimer() {
      return this.timer;
   }

   public PipelineRunStats setTimer(UsageTimer timer) {
      this.timer = timer;
      return this;
   }

   public long getRunnerCount() {
      return this.runnerCount;
   }

   public PipelineRunStats setRunnerCount(long runnerCount) {
      this.runnerCount = runnerCount;
      return this;
   }

   public PipelineRunStats setRunnerCount(Pipeline p) {
      if (p != null) {
         this.setRunnerCount((long)p.getNumOfRunners());
      }

      return this;
   }

   public PipelineRunStats setControlHubJobRunCount(long controlHubJobRunCount) {
      this.controlHubJobRunCount = controlHubJobRunCount;
      return this;
   }

   public PipelineRunStats setControlHubJobRunCount(Pipeline p) {
      if (p != null && p.getControlHubJobRunCount() != null) {
         this.controlHubJobRunCount = p.getControlHubJobRunCount();
      }

      return this;
   }

   public String getExecutionMode() {
      return this.executionMode;
   }

   public PipelineRunStats setExecutionMode(String executionMode) {
      this.executionMode = executionMode;
      return this;
   }

   public PipelineRunStats setExecutionMode(PipelineConfiguration conf) {
      this.setExecutionMode(conf.getConfiguration("executionMode").getValue().toString());
      return this;
   }

   public String getFinalState() {
      return this.finalState;
   }

   public PipelineRunStats setFinalState(String finalState) {
      this.finalState = finalState;
      return this;
   }

   public PipelineRunStats setMeteringParameters(MeteringParameters meteringParameters) {
      this.setJobId(meteringParameters.getJobId());
      this.setJobActiveId(meteringParameters.getJobActiveId());
      this.setRunId(meteringParameters.getRunId());
      this.setUserId(meteringParameters.getUser());
      return this;
   }

   public String getJobId() {
      return this.jobId;
   }

   public PipelineRunStats setJobId(String jobId) {
      this.jobId = jobId;
      return this;
   }

   public String getJobActiveId() {
      return this.jobActiveId;
   }

   public PipelineRunStats setJobActiveId(String jobActiveId) {
      this.jobActiveId = jobActiveId;
      return this;
   }

   public String getRunId() {
      return this.runId;
   }

   public PipelineRunStats setRunId(String runId) {
      this.runId = runId;
      return this;
   }

   public String getUserId() {
      return this.userId;
   }

   public long getControlHubJobRunCount() {
      return this.controlHubJobRunCount;
   }

   public long getInputRecordCount() {
      return this.inputRecordCount.get();
   }

   public long getOutputRecordCount() {
      return this.outputRecordCount.get();
   }

   public long getErrorRecordCount() {
      return this.errorRecordCount.get();
   }

   public PipelineRunStats incrementInputRecordCount(long i) {
      this.inputRecordCount.addAndGet(i);
      return this;
   }

   public PipelineRunStats incrementErrorRecordCount(long i) {
      this.errorRecordCount.addAndGet(i);
      return this;
   }

   public PipelineRunStats incrementOutputRecordCount(long i) {
      this.outputRecordCount.addAndGet(i);
      return this;
   }

   public PipelineRunStats setUserId(String userId) {
      this.userId = userId;
      return this;
   }

   public long getBatchTime() {
      return this.batchTime.get();
   }

   public PipelineRunStats incrementBatchTime(long time) {
      this.batchTime.addAndGet(time);
      return this;
   }

   public long getBatchLocalIdleTime() {
      return this.batchLocalIdleTime.get();
   }

   public PipelineRunStats incrementBatchLocalIdleTime(long time) {
      this.batchLocalIdleTime.addAndGet(time);
      return this;
   }

   public long getBatchRemoteIdleTime() {
      return this.batchRemoteIdleTime.get();
   }

   public PipelineRunStats incrementBatchRemoteIdleTime(long time) {
      this.batchRemoteIdleTime.addAndGet(time);
      return this;
   }

   public PipelineRunStats roll() {
      return (new PipelineRunStats()).setStartTime(this.getStartTime()).setTimer(this.getTimer().roll()).setRunnerCount(this.getRunnerCount()).setExecutionMode(this.getExecutionMode()).setFinalState(this.getFinalState()).setJobId(this.getJobId()).setJobActiveId(this.getJobActiveId()).setRunId(this.getRunId()).setUserId(this.getUserId()).setControlHubJobRunCount(this.getControlHubJobRunCount()).incrementBatchTime(0L).incrementBatchLocalIdleTime(0L).incrementBatchRemoteIdleTime(0L).incrementInputRecordCount(0L).incrementOutputRecordCount(0L).incrementErrorRecordCount(0L);
   }

   public PipelineRunStats snapshot() {
      return (new PipelineRunStats()).setStartTime(this.getStartTime()).setTimer(this.getTimer().snapshot()).setRunnerCount(this.getRunnerCount()).setExecutionMode(this.getExecutionMode()).setFinalState(this.getFinalState()).setJobId(this.getJobId()).setJobActiveId(this.getJobActiveId()).setRunId(this.getRunId()).setUserId(this.getUserId()).setControlHubJobRunCount(this.getControlHubJobRunCount()).incrementBatchTime(this.getBatchTime()).incrementBatchLocalIdleTime(this.getBatchLocalIdleTime()).incrementBatchRemoteIdleTime(this.getBatchRemoteIdleTime()).incrementInputRecordCount(this.getInputRecordCount()).incrementOutputRecordCount(this.getOutputRecordCount()).incrementErrorRecordCount(this.getErrorRecordCount());
   }
}
