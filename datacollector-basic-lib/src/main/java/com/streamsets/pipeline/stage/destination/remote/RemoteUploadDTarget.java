package com.streamsets.pipeline.stage.destination.remote;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.lib.event.WholeFileProcessedEvent;

@StageDef(
   version = 7,
   label = "SFTP/FTP/FTPS Client",
   description = "Uses an SFTP/FTP/FTPS client to send data to a URL.",
   icon = "sftp-client.png",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   resetOffset = true,
   producesEvents = true,
   eventDefs = {WholeFileProcessedEvent.class},
   upgraderDef = "upgrader/RemoteUploadDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_jgs_4fw_pgb",
   tags = {"SFTP", "FTP", "FTPS", "Secure", "Transfer", "Protocol", "File"}
)
@HideConfigs({"conf.dataFormatConfig.includeChecksumInTheEvents", "conf.remoteConfig.disableReadAheadStream"})
@GenerateResourceBundle
@ConfigGroups(Groups.class)
public class RemoteUploadDTarget extends DTarget {
   @ConfigDefBean
   public RemoteUploadConfigBean conf;

   protected Target createTarget() {
      return new RemoteUploadTarget(this.conf);
   }
}
