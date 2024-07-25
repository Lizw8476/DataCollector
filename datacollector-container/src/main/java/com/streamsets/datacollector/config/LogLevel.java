package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum LogLevel implements Label {
   OFF("OFF"),
   FATAL("FATAL"),
   ERROR("ERROR"),
   WARN("WARN"),
   INFO("INFO"),
   DEBUG("DEBUG"),
   TRACE("TRACE");

   private final String label;

   private LogLevel(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static LogLevel[] $values() {
      return new LogLevel[]{OFF, FATAL, ERROR, WARN, INFO, DEBUG, TRACE};
   }
}
