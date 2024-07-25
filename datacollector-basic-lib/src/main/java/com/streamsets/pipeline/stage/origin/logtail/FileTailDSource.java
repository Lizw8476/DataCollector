package com.streamsets.pipeline.stage.origin.logtail;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.RawSource;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DSource;
import com.streamsets.pipeline.config.FileRawSourcePreviewer;

@StageDef(
   version = 7,
   label = "File Tail",
   description = "Tails a file. It handles rolling files within the same directory",
   icon = "fileTail.png",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.EDGE},
   outputStreams = FileTailOutputStreams.class,
   recordsByRef = true,
   upgrader = FileTailSourceUpgrader.class,
   upgraderDef = "upgrader/FileTailDSource.yaml",
   resetOffset = true,
   producesEvents = true,
   eventDefs = {StartEvent.class, EndEvent.class, ErrorEvent.class},
   onlineHelpRefUrl = "index.html?contextID=task_unq_wdw_yq",
   tags = {"File", "Tail"}
)
@RawSource(
   rawSourcePreviewer = FileRawSourcePreviewer.class
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class FileTailDSource extends DSource {
   @ConfigDefBean
   public FileTailConfigBean conf;

   protected Source createSource() {
      return new FileTailSource(this.conf);
   }
}
