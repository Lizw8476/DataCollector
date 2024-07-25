package com.streamsets.pipeline.lib.kafka.exception;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.StageException;

public class KafkaConnectionException extends StageException {
   public KafkaConnectionException(ErrorCode errorCode, Object... params) {
      super(errorCode, params);
   }
}
