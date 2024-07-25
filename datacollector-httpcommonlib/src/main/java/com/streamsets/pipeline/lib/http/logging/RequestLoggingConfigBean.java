package com.streamsets.pipeline.lib.http.logging;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import org.glassfish.jersey.logging.LoggingFeature;

public class RequestLoggingConfigBean {
   private static final int BASE_DISPLAY_POSITION = 200000;
   public static final String LOGGING_ENABLED_FIELD_NAME = "enableRequestLogging";
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Enable Request Logging",
      description = "Enable logging of HTTP request and response data.",
      defaultValue = "false",
      displayPosition = 200000,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public boolean enableRequestLogging = false;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Log Level",
      description = "The log level to use when logging messages (from java.util.logging package).",
      defaultValue = "FINE",
      displayPosition = 200010,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "enableRequestLogging",
      triggeredByValue = {"true"}
   )
   @ValueChooserModel(JulLogLevelChooserValues.class)
   public String logLevel = "FINE";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Verbosity",
      description = "The verbosity to use when logging messages (i.e. which type of request/response data).",
      defaultValue = "HEADERS_ONLY",
      displayPosition = 200020,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "enableRequestLogging",
      triggeredByValue = {"true"}
   )
   @ValueChooserModel(VerbosityChooserValues.class)
   public LoggingFeature.Verbosity verbosity;
   public static final String DEFAULT_MAX_ENTITY_SIZE_STR = "0";
   public static final int DEFAULT_MAX_ENTITY_SIZE = 0;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Max Entity Size",
      description = "The maximum entity size to log (in bytes). Entities larger than this value will not be logged.",
      defaultValue = "0",
      min = 0L,
      displayPosition = 200030,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "enableRequestLogging",
      triggeredByValue = {"true"}
   )
   @ValueChooserModel(JulLogLevelChooserValues.class)
   public int maxEntitySize;

   public RequestLoggingConfigBean() {
      this.verbosity = VerbosityChooserValues.DEFAULT_VERBOSITY;
      this.maxEntitySize = 0;
   }
}
