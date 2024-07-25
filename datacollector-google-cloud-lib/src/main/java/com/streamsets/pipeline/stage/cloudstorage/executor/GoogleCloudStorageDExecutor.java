package com.streamsets.pipeline.stage.cloudstorage.executor;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.Executor;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.PipelineLifecycleStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DExecutor;
import com.streamsets.pipeline.stage.cloudstorage.executor.domain.GroupTab;

@StageDef(
   version = 1,
   label = "Google Cloud Storage",
   description = "Executes basic object operations on Google Cloud Storage.",
   icon = "cloud-storage-logo.png",
   producesEvents = true,
   upgraderDef = "upgrader/GoogleCloudStorageDExecutor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_lkw_w55_ypb",
   tags = {"GCP", "Google", "Cloud", "Platform", "Storage"}
)
@ConfigGroups(GroupTab.class)
@PipelineLifecycleStage
@GenerateResourceBundle
public class GoogleCloudStorageDExecutor extends DExecutor {
   @ConfigDefBean
   public GoogleCloudStorageExecutorConfig config;

   protected Executor createExecutor() {
      return new GoogleCloudStorageExecutor(this.config);
   }
}
