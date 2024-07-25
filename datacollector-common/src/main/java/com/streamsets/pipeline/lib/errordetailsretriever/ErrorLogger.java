package com.streamsets.pipeline.lib.errordetailsretriever;

import com.streamsets.pipeline.lib.properties.PropertiesBackedEnum;
import java.util.Properties;

public enum ErrorLogger implements PropertiesBackedEnum {
   FormattedErrorInformation("FormattedErrorInformation"),
   FormattedExceptionInformation("FormattedExceptionInformation"),
   FormattedRemediationSteps("FormattedRemediationSteps");

   private static final Properties properties = new Properties();
   private final String property;
   private String value;

   private ErrorLogger(String property) {
      this.property = property;
   }

   public String getTemplate() {
      return this.value();
   }

   public Properties getProperties() {
      return properties;
   }

   public String getKey() {
      return this.property;
   }

   public void setKey(String key) {
   }

   public String getValue() {
      return this.value;
   }

   public void setValue(String value) {
      this.value = value;
   }

   // $FF: synthetic method
   private static ErrorLogger[] $values() {
      return new ErrorLogger[]{FormattedErrorInformation, FormattedExceptionInformation, FormattedRemediationSteps};
   }

   public static enum RemediationStepsParameters {
      remediation_steps;

      // $FF: synthetic method
      private static RemediationStepsParameters[] $values() {
         return new RemediationStepsParameters[]{remediation_steps};
      }
   }

   public static enum ExceptionInformationParameters {
      human_readable_message,
      error_code,
      formatted_remediation_steps,
      technical_message,
      stack_trace;

      // $FF: synthetic method
      private static ExceptionInformationParameters[] $values() {
         return new ExceptionInformationParameters[]{human_readable_message, error_code, formatted_remediation_steps, technical_message, stack_trace};
      }
   }

   public static enum ErrorInformationParameters {
      human_readable_message,
      error_code,
      formatted_remediation_steps,
      technical_message;

      // $FF: synthetic method
      private static ErrorInformationParameters[] $values() {
         return new ErrorInformationParameters[]{human_readable_message, error_code, formatted_remediation_steps, technical_message};
      }
   }
}
