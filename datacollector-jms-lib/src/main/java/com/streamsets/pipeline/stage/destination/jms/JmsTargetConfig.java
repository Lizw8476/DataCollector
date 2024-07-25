package com.streamsets.pipeline.stage.destination.jms;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.jms.config.BaseJmsConfig;

public class JmsTargetConfig extends BaseJmsConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "JMS Destination Name",
      description = "Queue or topic name",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class},
      group = "JMS"
   )
   public String destinationName;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Include Headers",
      description = "Includes all record header attributes with the \"jms.header.\" prefix in destination messages",
      displayPosition = 100,
      displayMode = DisplayMode.ADVANCED,
      group = "JMS"
   )
   public boolean includeHeaders = false;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Remove Header Prefix",
      description = "Removes the \"jms.header.\" prefix from record header attribute names",
      displayPosition = 100,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "includeHeaders",
      triggeredByValue = {"true"},
      group = "JMS"
   )
   public boolean removeHeaderPrefix = false;
}
