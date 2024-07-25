package com.streamsets.pipeline.api;

public interface ErrorCode {
   String getCode();

   String getMessage();

   default String getTechnicalMessage() {
      return this.getMessage();
   }

   default String getRemediationSteps() {
      return "";
   }
}
