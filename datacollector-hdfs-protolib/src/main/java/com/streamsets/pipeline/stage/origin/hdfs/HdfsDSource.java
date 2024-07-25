package com.streamsets.pipeline.stage.origin.hdfs;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.RawSource;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.config.FileRawSourcePreviewer;
import com.streamsets.pipeline.config.OriginAvroSchemaSource;
import com.streamsets.pipeline.lib.dirspooler.filesystem.SpoolDirConfigBean;
import com.streamsets.pipeline.lib.event.FinishedFileEvent;
import com.streamsets.pipeline.lib.event.NewFileEvent;
import com.streamsets.pipeline.lib.event.NoMoreDataEvent;

@StageDef(
   version = 8,
   label = "Hadoop FS Standalone",
   description = "Reads files from a Hadoop file system",
   icon = "hdfs-multithreaded.png",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   resetOffset = true,
   producesEvents = true,
   eventDefs = {NewFileEvent.class, FinishedFileEvent.class, NoMoreDataEvent.class},
   upgraderDef = "upgrader/HdfsDSource.yaml",
   onlineHelpRefUrl = "index.html#/datacollector/UserGuide/Origins/HDFSStandalone.html#task_l3t_sdm_hdb",
   tags = {"HDFS", "Hadoop", "File", "FileSystem", "FS", "Standalone"}
)
@RawSource(
   rawSourcePreviewer = FileRawSourcePreviewer.class
)
@ConfigGroups(Groups.class)
@HideConfigs({"conf.allowLateDirectory", "conf.dataFormatConfig.verifyChecksum", "conf.dataFormatConfig.avroSchemaSource"})
@GenerateResourceBundle
public class HdfsDSource extends DPushSource {
   @ConfigDefBean
   public SpoolDirConfigBean conf;
   @ConfigDefBean
   public HdfsSourceConfigBean hdfsConf;

   protected PushSource createPushSource() {
      if (this.conf.dataFormat == DataFormat.AVRO) {
         this.conf.dataFormatConfig.avroSchemaSource = OriginAvroSchemaSource.SOURCE;
      }

      return new HdfsSource(this.conf, this.hdfsConf);
   }
}
