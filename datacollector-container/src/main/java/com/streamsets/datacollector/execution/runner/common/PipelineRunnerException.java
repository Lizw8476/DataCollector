package com.streamsets.datacollector.execution.runner.common;

import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.pipeline.api.ErrorCode;

public class PipelineRunnerException extends PipelineException {
   public PipelineRunnerException(ErrorCode errorCode, Object... params) {
      super(errorCode, params);
   }
}
