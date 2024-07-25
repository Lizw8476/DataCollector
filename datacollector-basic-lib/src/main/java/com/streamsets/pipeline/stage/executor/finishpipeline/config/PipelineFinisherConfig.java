package com.streamsets.pipeline.stage.executor.finishpipeline.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class PipelineFinisherConfig {
   private static final String DEFAULT_EVENT_TYPE = "no-more-data";
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      label = "React to Events",
      defaultValue = "false",
      description = "Reacts to events. When active, records that are not events are sent to error.",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = ""
   )
   public boolean reactToEvents = false;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "no-more-data",
      label = "Event Type",
      description = "Event type to react to. Other types of events are sent to error.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "",
      dependsOn = "reactToEvents",
      triggeredByValue = {"true"}
   )
   public String eventType = "no-more-data";
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Reset Origin",
      defaultValue = "false",
      description = "Resets the origin after the executor stops the pipeline. When enabled, the origin processes all available data each time the pipeline runs.",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "FINISHER"
   )
   public boolean resetOffset = false;
}
