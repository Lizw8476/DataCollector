package com.streamsets.pipeline.lib.errordetailsretriever;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.impl.Utils;
import org.apache.commons.lang3.exception.ExceptionUtils;

public class ErrorLogFormatter {
   private static final String PARAM_INITIAL_CHAR = "${";
   private static final String PARAM_FINAL_CHAR = "}";
   private static final String EMPTY_REMEDIATION_STEPS = "";
   private static final String READABLE_ERROR_MESSAGE_PARAM;
   private static final String ERROR_CODE_PARAM;
   private static final String ERROR_REMEDIATION_STEPS_PARAM;
   private static final String TECHNICAL_ERROR_MESSAGE_PARAM;
   private static final String READABLE_EXCEPTION_MESSAGE_PARAM;
   private static final String EXCEPTION_CODE_PARAM;
   private static final String EXCEPTION_REMEDIATION_STEPS_PARAM;
   private static final String TECHNICAL_EXCEPTION_MESSAGE_PARAM;
   private static final String STACK_TRACE_PARAM;
   private static final String REMEDIATION_STEPS_PARAM;

   private ErrorLogFormatter() {
   }

   public static String formatError(ErrorCode errorCode, Object... messageParams) {
      String message = ErrorLogger.FormattedErrorInformation.getTemplate();
      String formattedRemediationSteps = generateFormattedRemediationSteps(errorCode, messageParams);
      message = message.replace(READABLE_ERROR_MESSAGE_PARAM, Utils.format(errorCode.getMessage(), messageParams)).replace(ERROR_CODE_PARAM, errorCode.getCode()).replace(ERROR_REMEDIATION_STEPS_PARAM, formattedRemediationSteps).replace(TECHNICAL_ERROR_MESSAGE_PARAM, Utils.format(errorCode.getTechnicalMessage(), messageParams));
      return message;
   }

   public static String formatException(ErrorCode errorCode, Exception e, Object... messageParams) {
      String message = ErrorLogger.FormattedExceptionInformation.getTemplate();
      String formattedRemediationSteps = generateFormattedRemediationSteps(errorCode, messageParams);
      message = message.replace(READABLE_EXCEPTION_MESSAGE_PARAM, Utils.format(errorCode.getMessage(), messageParams)).replace(EXCEPTION_CODE_PARAM, errorCode.getCode()).replace(EXCEPTION_REMEDIATION_STEPS_PARAM, formattedRemediationSteps).replace(TECHNICAL_EXCEPTION_MESSAGE_PARAM, Utils.format(errorCode.getTechnicalMessage(), messageParams)).replace(STACK_TRACE_PARAM, ExceptionUtils.getStackTrace(e));
      return message;
   }

   private static String generateFormattedRemediationSteps(ErrorCode errorCode, Object... messageParams) {
      String formattedRemediationSteps = "";
      if (!errorCode.getRemediationSteps().isEmpty()) {
         formattedRemediationSteps = ErrorLogger.FormattedRemediationSteps.getTemplate().replace(REMEDIATION_STEPS_PARAM, Utils.format(errorCode.getRemediationSteps(), messageParams));
      }

      return formattedRemediationSteps;
   }

   static {
      READABLE_ERROR_MESSAGE_PARAM = "${" + ErrorLogger.ErrorInformationParameters.human_readable_message.name() + "}";
      ERROR_CODE_PARAM = "${" + ErrorLogger.ErrorInformationParameters.error_code.name() + "}";
      ERROR_REMEDIATION_STEPS_PARAM = "${" + ErrorLogger.ErrorInformationParameters.formatted_remediation_steps.name() + "}";
      TECHNICAL_ERROR_MESSAGE_PARAM = "${" + ErrorLogger.ErrorInformationParameters.technical_message.name() + "}";
      READABLE_EXCEPTION_MESSAGE_PARAM = "${" + ErrorLogger.ExceptionInformationParameters.human_readable_message.name() + "}";
      EXCEPTION_CODE_PARAM = "${" + ErrorLogger.ExceptionInformationParameters.error_code.name() + "}";
      EXCEPTION_REMEDIATION_STEPS_PARAM = "${" + ErrorLogger.ExceptionInformationParameters.formatted_remediation_steps.name() + "}";
      TECHNICAL_EXCEPTION_MESSAGE_PARAM = "${" + ErrorLogger.ExceptionInformationParameters.technical_message.name() + "}";
      STACK_TRACE_PARAM = "${" + ErrorLogger.ExceptionInformationParameters.stack_trace.name() + "}";
      REMEDIATION_STEPS_PARAM = "${" + ErrorLogger.RemediationStepsParameters.remediation_steps.name() + "}";
   }
}
