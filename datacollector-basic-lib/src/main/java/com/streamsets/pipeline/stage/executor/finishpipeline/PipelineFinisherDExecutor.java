package com.streamsets.pipeline.stage.executor.finishpipeline;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.Executor;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageBehaviorFlags;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DExecutor;
import com.streamsets.pipeline.stage.executor.finishpipeline.config.PipelineFinisherConfig;

@GenerateResourceBundle
@StageDef(
   version = 2,
   label = "Pipeline Finisher Executor",
   description = "Forces pipeline to transition to Finished after receiving an event.",
   icon = "finisher.png",
   flags = {StageBehaviorFlags.PASSTHROUGH},
   upgraderDef = "upgrader/PipelineFinisherDExecutor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_lrm_pws_3z",
   tags = {"Finisher", "Executor", "Pipeline"}
)
@ConfigGroups(Groups.class)
public class PipelineFinisherDExecutor extends DExecutor {
   @ConfigDefBean
   public PipelineFinisherConfig config = new PipelineFinisherConfig();

   protected Executor createExecutor() {
      return new PipelineFinisherExecutor(this.config);
   }
}
