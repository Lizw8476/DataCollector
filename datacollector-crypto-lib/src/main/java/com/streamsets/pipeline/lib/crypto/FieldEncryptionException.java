package com.streamsets.pipeline.lib.crypto;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.StageException;

public class FieldEncryptionException extends StageException {
   public FieldEncryptionException(ErrorCode errorCode, Object... params) {
      super(errorCode, params);
   }
}
