package com.streamsets.datacollector.execution.manager;

import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.pipeline.api.ErrorCode;

public class PipelineManagerException extends PipelineException {
   public PipelineManagerException(ErrorCode errorCode, Object... params) {
      super(errorCode, params);
   }
}
