package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum LogMode implements Label {
   COMMON_LOG_FORMAT("Common Log Format"),
   COMBINED_LOG_FORMAT("Combined Log Format"),
   APACHE_ERROR_LOG_FORMAT("Apache Error Log Format"),
   APACHE_CUSTOM_LOG_FORMAT("Apache Access Log Custom Format"),
   REGEX("Regular Expression"),
   GROK("Grok Pattern"),
   LOG4J("Log4j"),
   CEF("Common Event Format (CEF)"),
   LEEF("Log Event Extended Format (LEEF)");

   private final String label;

   private LogMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static LogMode[] $values() {
      return new LogMode[]{COMMON_LOG_FORMAT, COMBINED_LOG_FORMAT, APACHE_ERROR_LOG_FORMAT, APACHE_CUSTOM_LOG_FORMAT, REGEX, GROK, LOG4J, CEF, LEEF};
   }
}
