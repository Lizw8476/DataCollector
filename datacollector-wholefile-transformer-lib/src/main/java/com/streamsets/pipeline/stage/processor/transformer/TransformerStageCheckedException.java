package com.streamsets.pipeline.stage.processor.transformer;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.StageException;

public class TransformerStageCheckedException extends StageException {
   public TransformerStageCheckedException(ErrorCode errorCode, Object... params) {
      super(errorCode, params);
   }
}
