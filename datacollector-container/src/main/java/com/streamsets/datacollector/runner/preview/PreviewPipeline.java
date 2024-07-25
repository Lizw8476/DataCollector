package com.streamsets.datacollector.runner.preview;

import com.streamsets.datacollector.execution.runner.common.PipelineStopReason;
import com.streamsets.datacollector.runner.Pipeline;
import com.streamsets.datacollector.runner.PipelineRuntimeException;
import com.streamsets.datacollector.runner.StageOutput;
import com.streamsets.datacollector.validation.Issue;
import com.streamsets.datacollector.validation.Issues;
import com.streamsets.pipeline.api.StageException;
import java.util.Collections;
import java.util.List;

public class PreviewPipeline {
   private final String name;
   private final String rev;
   private final Pipeline pipeline;
   private final Issues issues;

   public PreviewPipeline(String name, String rev, Pipeline pipeline, Issues issues) {
      this.name = name;
      this.rev = rev;
      this.issues = issues;
      this.pipeline = pipeline;
   }

   public Pipeline getPipeline() {
      return this.pipeline;
   }

   public PreviewPipelineOutput run() throws StageException, PipelineRuntimeException {
      return this.run(Collections.EMPTY_LIST);
   }

   public PreviewPipelineOutput run(List<StageOutput> stageOutputsToOverride) throws StageException, PipelineRuntimeException {
      List<Issue> initIssues = this.pipeline.init(true);
      if (initIssues.isEmpty()) {
         this.pipeline.run(stageOutputsToOverride);
         return new PreviewPipelineOutput(this.issues, this.pipeline.getRunner());
      } else {
         this.issues.addAll(initIssues);
         throw new PipelineRuntimeException(this.issues);
      }
   }

   public List<Issue> validateConfigs() throws StageException {
      return this.pipeline.validateConfigs();
   }

   public void destroy(PipelineStopReason reason) throws StageException, PipelineRuntimeException {
      this.pipeline.destroy(true, reason);
   }
}
