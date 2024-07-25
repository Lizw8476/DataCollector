package com.streamsets.pipeline.stage.destination.hive.queryexecutor;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.Executor;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.PipelineLifecycleStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DExecutor;

@StageDef(
   version = 5,
   label = "Hive Query",
   description = "Executes Hive or Impala queries.",
   icon = "hive-executor.png",
   privateClassLoader = true,
   producesEvents = true,
   upgrader = HiveQueryExecutorUpgrader.class,
   upgraderDef = "upgrader/HiveQueryDExecutor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_mgm_4lk_fx",
   tags = {"Hive", "Query"}
)
@ConfigGroups(Groups.class)
@HideConfigs({"config.hiveConfigBean.maxCacheSize"})
@PipelineLifecycleStage
@GenerateResourceBundle
public class HiveQueryDExecutor extends DExecutor {
   @ConfigDefBean
   public HiveQueryExecutorConfig config;

   protected Executor createExecutor() {
      return new HiveQueryExecutor(this.config);
   }
}
