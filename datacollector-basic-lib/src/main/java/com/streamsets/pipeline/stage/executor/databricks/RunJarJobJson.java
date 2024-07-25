package com.streamsets.pipeline.stage.executor.databricks;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public class RunJarJobJson {
   private long jobId;
   private List parameters;

   public RunJarJobJson(long jobId, List parameters) {
      this.jobId = jobId;
      this.parameters = parameters;
   }

   @JsonProperty("job_id")
   public long getJobId() {
      return this.jobId;
   }

   @JsonProperty("jar_params")
   public List getParameters() {
      return this.parameters;
   }

   public void setJobId(int jobId) {
      this.jobId = (long)jobId;
   }

   public void setParameters(List parameters) {
      this.parameters = parameters;
   }
}
