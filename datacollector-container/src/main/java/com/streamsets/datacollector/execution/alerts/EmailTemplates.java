package com.streamsets.datacollector.execution.alerts;

import com.streamsets.pipeline.lib.properties.PropertiesBackedEnum;
import java.util.Properties;

public enum EmailTemplates implements PropertiesBackedEnum {
   AlertSubject("AlertSubject"),
   DateMask("DateMask"),
   PipelineUrl("PipelineUrl"),
   ErrorAlertWithFullInformation("ErrorAlertWithFullInformation"),
   ErrorAlertWithoutErrorDescription("ErrorAlertWithoutErrorDescription"),
   ErrorAlertWithoutErrorInformation("ErrorAlertWithoutErrorInformation"),
   ErrorNotificationWithFullInformation("ErrorNotificationWithFullInformation"),
   ErrorNotificationWithoutErrorDescription("ErrorNotificationWithoutErrorDescription"),
   ErrorNotificationWithoutErrorInformation("ErrorNotificationWithoutErrorInformation"),
   MetricAlert("MetricAlert"),
   PipelineStateChange("PipelineStateChange"),
   SDCStateChange("SDCStateChange");

   private static final Properties properties = new Properties();
   private final String property;
   private String value;

   private EmailTemplates(String property) {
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
   private static EmailTemplates[] $values() {
      return new EmailTemplates[]{AlertSubject, DateMask, PipelineUrl, ErrorAlertWithFullInformation, ErrorAlertWithoutErrorDescription, ErrorAlertWithoutErrorInformation, ErrorNotificationWithFullInformation, ErrorNotificationWithoutErrorDescription, ErrorNotificationWithoutErrorInformation, MetricAlert, PipelineStateChange, SDCStateChange};
   }

   public static enum SDCStateChangeParameters {
      message;

      // $FF: synthetic method
      private static SDCStateChangeParameters[] $values() {
         return new SDCStateChangeParameters[]{message};
      }
   }

   public static enum PipelineStateChangeParameters {
      message;

      // $FF: synthetic method
      private static PipelineStateChangeParameters[] $values() {
         return new PipelineStateChangeParameters[]{message};
      }
   }

   public static enum MetricAlertParameters {
      alert_name,
      alert_value,
      condition;

      // $FF: synthetic method
      private static MetricAlertParameters[] $values() {
         return new MetricAlertParameters[]{alert_name, alert_value, condition};
      }
   }

   public static enum ErrorNotificationWithoutErrorDescriptionParameters {
      error_code;

      // $FF: synthetic method
      private static ErrorNotificationWithoutErrorDescriptionParameters[] $values() {
         return new ErrorNotificationWithoutErrorDescriptionParameters[]{error_code};
      }
   }

   public static enum ErrorNotificationWithFullInformationParameters {
      description;

      // $FF: synthetic method
      private static ErrorNotificationWithFullInformationParameters[] $values() {
         return new ErrorNotificationWithFullInformationParameters[]{description};
      }
   }

   public static enum ErrorAlertWithoutErrorDescriptionParameters {
      error_code;

      // $FF: synthetic method
      private static ErrorAlertWithoutErrorDescriptionParameters[] $values() {
         return new ErrorAlertWithoutErrorDescriptionParameters[]{error_code};
      }
   }

   public static enum ErrorAlertWithFullInformationParameters {
      error_code,
      description;

      // $FF: synthetic method
      private static ErrorAlertWithFullInformationParameters[] $values() {
         return new ErrorAlertWithFullInformationParameters[]{error_code, description};
      }
   }

   public static enum GenericEmailParameters {
      pipeline_name,
      time,
      url;

      // $FF: synthetic method
      private static GenericEmailParameters[] $values() {
         return new GenericEmailParameters[]{pipeline_name, time, url};
      }
   }
}
