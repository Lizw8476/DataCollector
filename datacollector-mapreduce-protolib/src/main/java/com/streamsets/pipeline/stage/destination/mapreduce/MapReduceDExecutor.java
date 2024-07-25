package com.streamsets.pipeline.stage.destination.mapreduce;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.Executor;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.PipelineLifecycleStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DExecutor;
import com.streamsets.pipeline.stage.destination.mapreduce.config.JobConfig;
import com.streamsets.pipeline.stage.destination.mapreduce.config.MapReduceConfig;

@StageDef(
   version = 3,
   upgrader = MapReduceExecutorUpgrader.class,
   upgraderDef = "upgrader/MapReduceDExecutor.yaml",
   label = "MapReduce",
   description = "Starts a MapReduce job",
   icon = "mapreduce-executor.png",
   privateClassLoader = true,
   producesEvents = true,
   onlineHelpRefUrl = "index.html?contextID=task_olh_bmk_fx",
   tags = {"MapReduce"}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
@PipelineLifecycleStage
public class MapReduceDExecutor extends DExecutor {
   @ConfigDefBean
   public MapReduceConfig mapReduceConfig;
   @ConfigDefBean
   public JobConfig jobConfig;

   protected Executor createExecutor() {
      return new MapReduceExecutor(this.mapReduceConfig, this.jobConfig);
   }
}
