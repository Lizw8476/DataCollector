package com.streamsets.pipeline.stage.destination.maprfs;

import com.streamsets.pipeline.api.Executor;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.PipelineLifecycleStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.stage.destination.hdfs.metadataexecutor.HdfsMetadataDExecutor;

@StageDef(
   version = 1,
   label = "MapR FS File Metadata",
   description = "Changes MapR FS file metadata such as renaming files or changing permissions.",
   icon = "mapr_xd.png",
   producesEvents = true,
   privateClassLoader = false,
   upgraderDef = "upgrader/MapRFSDExecutor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_v3c_bvh_z1b"
)
@GenerateResourceBundle
@PipelineLifecycleStage
public class MapRFSDExecutor extends HdfsMetadataDExecutor {
   protected Executor createExecutor() {
      if (this.connection.hdfsUri == null || this.connection.hdfsUri.isEmpty()) {
         this.connection.hdfsUri = "maprfs:///";
      }

      return super.createExecutor();
   }
}
