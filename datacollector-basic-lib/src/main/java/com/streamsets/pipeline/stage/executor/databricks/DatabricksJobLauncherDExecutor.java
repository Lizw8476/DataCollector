package com.streamsets.pipeline.stage.executor.databricks;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.Executor;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.PipelineLifecycleStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DExecutor;

@StageDef(
   version = 2,
   label = "Databricks Job Launcher",
   description = "Execute Jobs on Databricks Cloud",
   icon = "spark-logo-hd.png",
   upgraderDef = "upgrader/DatabricksJobLauncherDExecutor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_pvg_xhj_cfb",
   producesEvents = true,
   tags = {"Jobs", "Databricks", "Launcher"}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
@PipelineLifecycleStage
public class DatabricksJobLauncherDExecutor extends DExecutor {
   @ConfigDefBean
   public DatabricksConfigBean conf = new DatabricksConfigBean();

   protected Executor createExecutor() {
      return new DatabricksJobExecutor(this.conf);
   }
}
