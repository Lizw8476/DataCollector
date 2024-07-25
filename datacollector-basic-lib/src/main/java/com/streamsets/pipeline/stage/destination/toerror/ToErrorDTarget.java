package com.streamsets.pipeline.stage.destination.toerror;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageBehaviorFlags;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.lib.el.RecordEL;

@StageDef(
   version = 2,
   label = "To Error",
   description = "Sends records to the pipeline configured error records handling",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EDGE, ExecutionMode.EMR_BATCH},
   icon = "toerror.png",
   flags = {StageBehaviorFlags.PURE_FUNCTION},
   upgraderDef = "upgrader/ToErrorDTarget.yaml",
   onlineHelpRefUrl = "index.html#datacollector/UserGuide/Destinations/ToError.html"
)
@HideConfigs(
   preconditions = true,
   onErrorRecord = true
)
@GenerateResourceBundle
public class ToErrorDTarget extends DTarget {
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Stop Pipeline on Error",
      displayPosition = 10,
      displayMode = DisplayMode.ADVANCED
   )
   public boolean stopPipelineOnError;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Error Message",
      elDefs = {RecordEL.class},
      evaluation = Evaluation.EXPLICIT,
      displayPosition = 60,
      displayMode = DisplayMode.ADVANCED,
      defaultValue = "Sent to error by previous stage",
      dependsOn = "stopPipelineOnError",
      triggeredByValue = {"true"}
   )
   public String errorMessage;

   public ToErrorDTarget() {
      this.errorMessage = Errors.TOERROR_00.getMessage();
   }

   protected Target createTarget() {
      return new ToErrorTarget(this.stopPipelineOnError, this.errorMessage);
   }
}
