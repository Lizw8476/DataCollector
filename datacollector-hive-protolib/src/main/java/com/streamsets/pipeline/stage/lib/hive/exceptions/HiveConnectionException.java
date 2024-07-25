package com.streamsets.pipeline.stage.lib.hive.exceptions;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.StageException;

public class HiveConnectionException extends StageException {
   private final String objectName;

   public HiveConnectionException(ErrorCode errorCode, String objectName, Object... params) {
      super(errorCode, params);
      this.objectName = objectName;
   }

   public String getObjectName() {
      return this.objectName;
   }
}
