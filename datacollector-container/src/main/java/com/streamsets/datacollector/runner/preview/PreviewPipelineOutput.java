package com.streamsets.datacollector.runner.preview;

import com.codahale.metrics.MetricRegistry;
import com.streamsets.datacollector.runner.PipelineRunner;
import com.streamsets.datacollector.validation.Issues;
import java.util.List;

public class PreviewPipelineOutput {
   private final Issues issues;
   private final MetricRegistry metrics;
   private final List batchesOutput;

   public PreviewPipelineOutput(Issues issues, PipelineRunner runner) {
      this.issues = issues;
      this.metrics = runner.getMetrics();
      this.batchesOutput = runner.getBatchesOutput();
   }

   public Issues getIssues() {
      return this.issues;
   }

   public MetricRegistry getMetrics() {
      return this.metrics;
   }

   public List getBatchesOutput() {
      return this.batchesOutput;
   }
}
