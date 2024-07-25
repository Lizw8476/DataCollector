package com.streamsets.pipeline.stage.executor.databricks;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;

public class RunNotebookJobJson {
   private long jobId;
   private Map notebookParams;

   public RunNotebookJobJson(long jobId, Map notebookParams) {
      this.jobId = jobId;
      this.notebookParams = notebookParams;
   }

   @JsonProperty("job_id")
   public long getJobId() {
      return this.jobId;
   }

   public void setJobId(int jobId) {
      this.jobId = (long)jobId;
   }

   @JsonProperty("notebook_params")
   public Map getNotebookParams() {
      return this.notebookParams;
   }

   public void setNotebookParams(Map notebookParams) {
      this.notebookParams = notebookParams;
   }
}
