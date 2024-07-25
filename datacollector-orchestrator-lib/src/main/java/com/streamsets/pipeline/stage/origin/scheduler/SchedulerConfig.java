package com.streamsets.pipeline.stage.origin.scheduler;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.TimeZoneChooserValues;

public class SchedulerConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "0 0/1 * 1/1 * ? *",
      label = "Cron Schedule",
      description = "Cron expression that defines when to generate a record",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "CRON"
   )
   public String cronExpression;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "UTC",
      label = "Time Zone",
      description = "The time zone in which to base the schedule",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "CRON"
   )
   @ValueChooserModel(TimeZoneChooserValues.class)
   public String timeZoneID = "UTC";
}
