package com.streamsets.pipeline.stage.executor.databricks;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

public class RunJobResponseJson {
   private final long numberInJob;
   private final long runId;

   @JsonCreator
   public RunJobResponseJson(@JsonProperty("number_in_job") long numberInJob, @JsonProperty("run_id") long runId) {
      this.numberInJob = numberInJob;
      this.runId = runId;
   }

   public long getNumberInJob() {
      return this.numberInJob;
   }

   public long getRunId() {
      return this.runId;
   }
}
