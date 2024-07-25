package com.streamsets.pipeline.stage.destination.hdfs.metadataexecutor;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.Executor;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.PipelineLifecycleStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DExecutor;

@StageDef(
   version = 1,
   label = "HDFS File Metadata",
   description = "Changes HDFS file metadata such as renaming files or changing permissions.",
   icon = "hdfs-executor.png",
   privateClassLoader = true,
   upgraderDef = "upgrader/HdfsMetadataDExecutor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_m3v_5lk_fx",
   producesEvents = true,
   tags = {"HDFS", "Hadoop", "File", "FileSystem", "Distributed"}
)
@ConfigGroups(Groups.class)
@PipelineLifecycleStage
@GenerateResourceBundle
public class HdfsMetadataDExecutor extends DExecutor {
   @ConfigDefBean
   public HdfsConnectionConfig connection;
   @ConfigDefBean
   public HdfsActionsConfig actions;

   protected Executor createExecutor() {
      return new HdfsMetadataExecutor(this.connection, this.actions);
   }
}
