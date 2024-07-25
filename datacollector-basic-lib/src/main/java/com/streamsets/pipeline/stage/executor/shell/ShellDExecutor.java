package com.streamsets.pipeline.stage.executor.shell;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.Executor;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.PipelineLifecycleStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DExecutor;
import com.streamsets.pipeline.stage.executor.shell.config.ShellConfig;

@StageDef(
   version = 1,
   label = "Shell",
   description = "Executor allowing execution of a custom shell script.",
   icon = "shell.png",
   upgraderDef = "upgrader/ShellDExecutor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_kl1_kfy_pz",
   tags = {"Shell", "Scripting", "Script", "Code"}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
@PipelineLifecycleStage
public class ShellDExecutor extends DExecutor {
   @ConfigDefBean
   public ShellConfig config;

   protected Executor createExecutor() {
      return new ShellExecutor(this.config);
   }
}
