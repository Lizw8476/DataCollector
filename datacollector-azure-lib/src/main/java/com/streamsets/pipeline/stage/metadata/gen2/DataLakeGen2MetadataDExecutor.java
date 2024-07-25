package com.streamsets.pipeline.stage.metadata.gen2;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.Executor;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.PipelineLifecycleStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DExecutor;
import com.streamsets.pipeline.stage.destination.hdfs.metadataexecutor.HdfsActionsConfig;

@StageDef(
   version = 2,
   label = "ADLS Gen2 File Metadata",
   description = "Changes ADLS Gen2 file metadata, such as renaming files or changing permissions",
   icon = "data-lake-metadata-executor-gen2.png",
   privateClassLoader = true,
   upgrader = DataLakeGen2MetadataUpgrader.class,
   onlineHelpRefUrl = "index.html?contextID=task_uwz_m45_rhb",
   producesEvents = true,
   tags = {"ADLS", "ADLS2", "Azure", "Data", "Lake", "Storage", "Gen1", "Microsoft"}
)
@ConfigGroups(DataLakeGen2MetadataGroups.class)
@HideConfigs({"connection.hdfsUri", "connection.hdfsUser", "connection.hdfsKerberos", "connection.hdfsConfDir", "connection.hdfsConfigs"})
@PipelineLifecycleStage
@GenerateResourceBundle
public class DataLakeGen2MetadataDExecutor extends DExecutor {
   @ConfigDefBean
   public DataLakeGen2ConnectionConfig connection;
   @ConfigDefBean
   public HdfsActionsConfig actions;

   protected Executor createExecutor() {
      return new DataLakeGen2MetadataExecutor(this.connection, this.actions);
   }
}
