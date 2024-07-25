package com.streamsets.pipeline.stage.webclient.common.condition.error;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.ErrorMessage;

public class WebClientException extends Exception {
   private final transient ErrorCode errorCode;
   private final transient ErrorMessage errorMessage;
   private final transient Object[] parameters;

   public WebClientException(ErrorCode errorCode, Object... parameters) {
      this.errorCode = errorCode;
      this.parameters = parameters;
      this.errorMessage = new ErrorMessage(errorCode, parameters);
      Throwable cause = getCause(parameters);
      if (cause != null) {
         this.initCause(cause);
      }

   }

   public StageException toStageException() {
      return new StageException(this.errorCode, new Object[]{this.parameters, this});
   }

   private static Throwable getCause(Object... parameters) {
      Throwable throwable = null;
      if (parameters.length > 0 && parameters[parameters.length - 1] instanceof Throwable) {
         throwable = (Throwable)parameters[parameters.length - 1];
      }

      return throwable;
   }

   public ErrorCode getErrorCode() {
      return this.errorCode;
   }

   public Object[] getParameters() {
      return this.parameters;
   }

   public String getMessage() {
      return this.errorMessage.getNonLocalized();
   }

   public String getLocalizedMessage() {
      return this.errorMessage.getLocalized();
   }
}
