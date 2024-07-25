package com.streamsets.datacollector.pipeline.executor.spark;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.Executor;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.PipelineLifecycleStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DExecutor;

@StageDef(
   version = 3,
   label = "Spark",
   description = "Run Spark Applications",
   icon = "spark-logo-hd.png",
   upgrader = SparkExecutorUpgrader.class,
   upgraderDef = "upgrader/SparkDExecutor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_cdw_wxb_1z",
   producesEvents = true,
   tags = {"Spark"}
)
@ConfigGroups(Groups.class)
@HideConfigs({"conf.yarnConfigBean.waitForCompletion"})
@GenerateResourceBundle
@PipelineLifecycleStage
public class SparkDExecutor extends DExecutor {
   @ConfigDefBean
   public SparkExecutorConfigBean conf = new SparkExecutorConfigBean();

   protected Executor createExecutor() {
      return new SparkExecutor(this.conf);
   }
}
