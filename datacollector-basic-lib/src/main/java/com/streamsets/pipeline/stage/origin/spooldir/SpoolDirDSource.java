package com.streamsets.pipeline.stage.origin.spooldir;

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
   version = 17,
   label = "Directory",
   description = "Reads files from a directory",
   icon = "directory.png",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.EDGE},
   recordsByRef = true,
   upgrader = SpoolDirSourceUpgrader.class,
   upgraderDef = "upgrader/SpoolDirDSource.yaml",
   resetOffset = true,
   producesEvents = true,
   eventDefs = {NewFileEvent.class, FinishedFileEvent.class, NoMoreDataEvent.class},
   onlineHelpRefUrl = "index.html?contextID=task_o5v_bp1_n3b",
   tags = {"Directory", "File", "FileSystem", "Local", "FS"}
)
@RawSource(
   rawSourcePreviewer = FileRawSourcePreviewer.class
)
@ConfigGroups(Groups.class)
@HideConfigs({"conf.dataFormatConfig.verifyChecksum", "conf.dataFormatConfig.avroSchemaSource"})
@GenerateResourceBundle
public class SpoolDirDSource extends DPushSource {
   @ConfigDefBean
   public SpoolDirConfigBean conf;

   protected PushSource createPushSource() {
      if (this.conf.dataFormat == DataFormat.AVRO) {
         this.conf.dataFormatConfig.avroSchemaSource = OriginAvroSchemaSource.SOURCE;
      }

      return new SpoolDirSource(this.conf);
   }
}
