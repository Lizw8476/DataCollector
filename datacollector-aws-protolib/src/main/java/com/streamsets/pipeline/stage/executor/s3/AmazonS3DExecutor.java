package com.streamsets.pipeline.stage.executor.s3;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.Executor;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.PipelineLifecycleStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DExecutor;
import com.streamsets.pipeline.stage.executor.s3.config.AmazonS3ExecutorConfig;

@StageDef(
   version = 3,
   label = "Amazon S3",
   description = "Executes metadata operation on Amazon Simple Storage (S3).",
   icon = "s3.png",
   producesEvents = true,
   upgraderDef = "upgrader/AmazonS3DExecutor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_nky_cnm_f1b",
   tags = {"Amazon", "AWS", "S3"}
)
@ConfigGroups(Groups.class)
@PipelineLifecycleStage
@GenerateResourceBundle
@HideConfigs({"config.s3Config.commonPrefix", "config.s3Config.delimiter"})
public class AmazonS3DExecutor extends DExecutor {
   @ConfigDefBean
   public AmazonS3ExecutorConfig config;

   protected Executor createExecutor() {
      return new AmazonS3Executor(this.config);
   }
}
