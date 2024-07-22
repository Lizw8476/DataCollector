package com.streamsets.pipeline.api;

import com.streamsets.pipeline.api.impl.ErrorMessage;
import java.util.List;

public class StageException extends RuntimeException {
   private final transient ErrorCode errorCode;
   private final transient ErrorMessage errorMessage;
   private final transient String prefixWithErrorLocation;
   private final transient Object[] params;
   private List antennaDoctorMessages;

   public StageException(ErrorCode errorCode, Object... params) {
      this("", errorCode, params);
   }

   public StageException(String stageIdentifier, ErrorCode errorCode, Object... params) {
      String prefixWithError = "";
      if (stageIdentifier != null && !stageIdentifier.isEmpty()) {
         prefixWithError = String.format("Failed at stage %s: ", stageIdentifier);
      }

      this.prefixWithErrorLocation = prefixWithError;
      this.errorCode = errorCode;
      this.params = params;
      this.antennaDoctorMessages = null;
      this.errorMessage = new ErrorMessage(errorCode, params);
      Throwable cause = getCause(params);
      if (cause != null) {
         this.initCause(cause);
      }

   }

   private static Throwable getCause(Object... params) {
      Throwable throwable = null;
      if (params.length > 0 && params[params.length - 1] instanceof Throwable) {
         throwable = (Throwable)params[params.length - 1];
      }

      return throwable;
   }

   public ErrorCode getErrorCode() {
      return this.errorCode;
   }

   public Object[] getParams() {
      return this.params;
   }

   public String getMessage() {
      return this.prefixWithErrorLocation + this.errorMessage.getNonLocalized();
   }

   public String getLocalizedMessage() {
      return this.prefixWithErrorLocation + this.errorMessage.getLocalized();
   }

   public List getAntennaDoctorMessages() {
      return this.antennaDoctorMessages;
   }

   public void setAntennaDoctorMessages(List antennaDoctorMessages) {
      this.antennaDoctorMessages = antennaDoctorMessages;
   }
}
