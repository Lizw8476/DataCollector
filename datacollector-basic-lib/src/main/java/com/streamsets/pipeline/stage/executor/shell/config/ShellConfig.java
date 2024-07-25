package com.streamsets.pipeline.stage.executor.shell.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import java.util.Collections;
import java.util.Map;

public class ShellConfig {
   @ConfigDef(
      required = false,
      type = Type.MAP,
      label = "Environment variables",
      description = "Variables that will be provided to the script as environment variables.",
      group = "ENVIRONMENT",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class},
      displayPosition = 10,
      displayMode = DisplayMode.BASIC
   )
   public Map environmentVariables = Collections.emptyMap();
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Timeout (ms)",
      defaultValue = "1000",
      description = "How long will the script be allowed to run. The time is in milliseconds.",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED,
      evaluation = Evaluation.EXPLICIT,
      elDefs = {TimeEL.class},
      group = "ENVIRONMENT"
   )
   public String timeout = "1000";
   @ConfigDef(
      required = true,
      type = Type.TEXT,
      label = "Script",
      group = "SCRIPT",
      mode = Mode.SHELL,
      evaluation = Evaluation.EXPLICIT,
      displayPosition = 10,
      displayMode = DisplayMode.BASIC
   )
   public String script;
}
