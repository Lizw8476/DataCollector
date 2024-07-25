package com.streamsets.pipeline.api.impl;

public interface LocalizableString {
   String getNonLocalized();

   String getLocalized();

   default String getHumanReadableMessage() {
      return "";
   }

   default String getErrorCode() {
      return "";
   }

   default String getTechnicalMessage() {
      return this.getLocalized();
   }

   default String getRemediationSteps() {
      return "";
   }
}
