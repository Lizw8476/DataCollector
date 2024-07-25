package com.streamsets.datacollector.store;

import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.pipeline.api.ErrorCode;

public class PipelineStoreException extends PipelineException {
   public PipelineStoreException(ErrorCode errorCode, Object... params) {
      super(errorCode, params);
   }
}
