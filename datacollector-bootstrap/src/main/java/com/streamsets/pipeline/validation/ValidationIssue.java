package com.streamsets.pipeline.validation;

import java.util.Map;

public interface ValidationIssue {
   Map getAdditionalInfo();

   String getMessage();

   String getErrorCode();

   String getInstanceName();

   String getServiceName();

   String getLevel();

   String getConfigGroup();

   String getConfigName();

   default String getHumanReadableMessage() {
      return "";
   }

   default String getTechnicalMessage() {
      return this.getMessage();
   }

   default String getRemediationSteps() {
      return "";
   }
}
