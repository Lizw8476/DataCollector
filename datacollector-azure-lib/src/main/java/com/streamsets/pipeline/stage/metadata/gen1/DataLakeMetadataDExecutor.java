package com.streamsets.pipeline.stage.metadata.gen1;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.Executor;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.PipelineLifecycleStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DExecutor;
import com.streamsets.pipeline.stage.destination.hdfs.metadataexecutor.HdfsActionsConfig;
import com.streamsets.pipeline.stage.metadata.DataLakeMetadataGroups;

/** @deprecated */
@StageDef(
   version = 1,
   label = "ADLS Gen1 File Metadata",
   description = "Changes ADLS Gen1 file metadata, such as renaming files or changing permissions",
   icon = "data-lake-metadata-executor-gen1.png",
   privateClassLoader = true,
   beta = true,
   upgraderDef = "upgrader/DataLakeMetadataDExecutor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_vpx_ys5_5hb",
   producesEvents = true,
   tags = {"ADLS", "ADLS1", "Azure", "Data", "Lake", "Storage", "Gen1", "Microsoft"}
)
@Deprecated
@ConfigGroups(DataLakeMetadataGroups.class)
@HideConfigs({"connection.hdfsUri", "connection.hdfsUser", "connection.hdfsKerberos", "connection.hdfsConfDir", "connection.hdfsConfigs"})
@PipelineLifecycleStage
@GenerateResourceBundle
public class DataLakeMetadataDExecutor extends DExecutor {
   @ConfigDefBean
   public DataLakeConnectionConfig connection;
   @ConfigDefBean
   public HdfsActionsConfig actions;

   protected Executor createExecutor() {
      return new DataLakeMetadataExecutor(this.connection, this.actions);
   }
}
