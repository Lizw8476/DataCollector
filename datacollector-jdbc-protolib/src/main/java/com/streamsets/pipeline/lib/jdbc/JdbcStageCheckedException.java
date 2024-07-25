package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.StageException;

public class JdbcStageCheckedException extends StageException {
   public JdbcStageCheckedException(ErrorCode errorCode, Object... params) {
      super(errorCode, params);
   }
}
