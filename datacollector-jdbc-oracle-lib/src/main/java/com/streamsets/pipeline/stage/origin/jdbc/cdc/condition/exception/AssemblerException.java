package com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.StageException;

public class AssemblerException extends StageException {
   public final boolean mustFail;

   public AssemblerException(boolean mustFail, ErrorCode errorCode, Object... parameters) {
      super(errorCode, parameters);
      this.mustFail = mustFail;
   }
}
