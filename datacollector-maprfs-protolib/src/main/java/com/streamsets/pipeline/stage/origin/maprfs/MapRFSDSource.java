package com.streamsets.pipeline.stage.origin.maprfs;

import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.lib.event.FinishedFileEvent;
import com.streamsets.pipeline.lib.event.NewFileEvent;
import com.streamsets.pipeline.lib.event.NoMoreDataEvent;
import com.streamsets.pipeline.stage.origin.hdfs.HdfsDSource;

@StageDef(
   version = 1,
   label = "MapR FS Standalone",
   description = "Reads files from a MapR filesystem",
   icon = "mapr_xd-multithreaded.png",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   resetOffset = true,
   producesEvents = true,
   eventDefs = {NewFileEvent.class, FinishedFileEvent.class, NoMoreDataEvent.class},
   upgraderDef = "upgrader/MapRFSDSource.yaml",
   onlineHelpRefUrl = "index.html#/datacollector/UserGuide/Origins/MapRFSStandalone.html#task_tpv_kqc_mdb",
   tags = {"MapR", "Standalone", "FS", "File", "FileSystem", "HDFS", "Hadoop"}
)
@GenerateResourceBundle
public class MapRFSDSource extends HdfsDSource {
   protected PushSource createPushSource() {
      if (this.hdfsConf.hdfsUri == null || this.hdfsConf.hdfsUri.isEmpty()) {
         this.hdfsConf.hdfsUri = "maprfs:///";
      }

      return super.createPushSource();
   }
}
