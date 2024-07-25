package com.streamsets.pipeline.stage.lib.hive.exceptions;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.StageException;

public class HiveStageCheckedException extends StageException {
   public HiveStageCheckedException(ErrorCode errorCode, Object... params) {
      super(errorCode, params);
   }
}
