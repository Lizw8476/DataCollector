package com.streamsets.datacollector.runner;

import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.datacollector.validation.Issues;
import com.streamsets.pipeline.api.ErrorCode;

public class PipelineRuntimeException extends PipelineException {
   private final Issues issues;

   public PipelineRuntimeException(ErrorCode errorCode, Object... params) {
      super(errorCode, params);
      this.issues = null;
   }

   public PipelineRuntimeException(Issues issues) {
      super(ContainerError.CONTAINER_0165, issues.getIssues());
      this.issues = issues;
   }

   public Issues getIssues() {
      return this.issues;
   }
}
