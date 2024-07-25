package com.streamsets.datacollector.util;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.impl.ErrorMessage;

public abstract class ErrorCodeException extends Exception {
   private final transient Object[] params;
   private final ErrorCode errorCode;
   private final ErrorMessage errorMessage;

   private static Throwable getCause(Object... params) {
      Throwable throwable = null;
      if (params.length > 0 && params[params.length - 1] instanceof Throwable) {
         throwable = (Throwable)params[params.length - 1];
      }

      return throwable;
   }

   public ErrorCodeException(ErrorCode errorCode, Object... params) {
      this.params = params;
      this.errorCode = errorCode;
      this.errorMessage = new ErrorMessage(errorCode, params);
      Throwable cause = getCause(params);
      if (cause != null) {
         this.initCause(cause);
      }

   }

   public ErrorMessage getErrorMessage() {
      return this.errorMessage;
   }

   public ErrorCode getErrorCode() {
      return this.errorCode;
   }

   public String getMessage() {
      return this.errorMessage.getNonLocalized();
   }

   public String getLocalizedMessage() {
      return this.errorMessage.getLocalized();
   }

   public String getHumanReadableMessage() {
      return this.errorMessage.getHumanReadableMessage();
   }

   public String getTechnicalMessage() {
      return this.errorMessage.getTechnicalMessage();
   }

   public String getRemediationSteps() {
      return this.errorMessage.getRemediationSteps();
   }

   public Object[] getParams() {
      return this.params;
   }
}
