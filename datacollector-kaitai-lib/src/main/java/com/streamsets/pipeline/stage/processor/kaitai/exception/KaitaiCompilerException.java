package com.streamsets.pipeline.stage.processor.kaitai.exception;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.impl.ErrorMessage;

public class KaitaiCompilerException extends Exception {
   private final Exception exception;
   private final ErrorCode errorCode;
   private final ErrorMessage errorMessage;

   public KaitaiCompilerException(ErrorCode errorCode, Object... parameters) {
      this.errorCode = errorCode;
      this.errorMessage = new ErrorMessage(errorCode, parameters);
      this.exception = new Exception(this.errorMessage.toString());
   }

   public KaitaiCompilerException(ErrorCode errorCode, Exception exception, Object... parameters) {
      this.errorCode = errorCode;
      this.exception = exception;
      this.errorMessage = new ErrorMessage(errorCode, parameters);
   }

   public Exception getException() {
      return this.exception;
   }

   public ErrorCode getErrorCode() {
      return this.errorCode;
   }

   public ErrorMessage getErrorMessage() {
      return this.errorMessage;
   }
}
