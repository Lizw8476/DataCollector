package com.streamsets.datacollector.restapi.bean;

import com.codahale.metrics.MetricRegistry;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.streamsets.datacollector.runner.preview.PreviewPipelineOutput;
import java.util.List;

public class PreviewPipelineOutputJson {
   private final PreviewPipelineOutput previewPipelineOutput;

   public PreviewPipelineOutputJson(PreviewPipelineOutput previewPipelineOutput) {
      this.previewPipelineOutput = previewPipelineOutput;
   }

   public IssuesJson getIssues() {
      return new IssuesJson(this.previewPipelineOutput.getIssues());
   }

   public MetricRegistry getMetrics() {
      return this.previewPipelineOutput.getMetrics();
   }

   public List getBatchesOutput() {
      return BeanHelper.wrapStageOutputLists(this.previewPipelineOutput.getBatchesOutput());
   }

   @JsonIgnore
   public PreviewPipelineOutput getPreviewPipelineOutput() {
      return this.previewPipelineOutput;
   }
}
