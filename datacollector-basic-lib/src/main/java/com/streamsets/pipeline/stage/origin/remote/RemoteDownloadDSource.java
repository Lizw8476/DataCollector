package com.streamsets.pipeline.stage.origin.remote;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DSource;
import com.streamsets.pipeline.lib.event.FinishedFileEvent;
import com.streamsets.pipeline.lib.event.NewFileEvent;
import com.streamsets.pipeline.lib.event.NoMoreDataEvent;

@StageDef(
   version = 11,
   label = "SFTP/FTP/FTPS Client",
   description = "Uses an SFTP/FTP/FTPS client to read data from a URL.",
   icon = "sftp-client.png",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   resetOffset = true,
   producesEvents = true,
   eventDefs = {NewFileEvent.class, FinishedFileEvent.class, NoMoreDataEvent.class},
   upgrader = RemoteDownloadSourceUpgrader.class,
   upgraderDef = "upgrader/RemoteDownloadDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_lfx_fzd_5v",
   tags = {"FTP", "FTPS", "SFTP", "Secure", "File", "Transfer", "Protocol"}
)
@HideConfigs({"conf.dataFormatConfig.verifyChecksum", "conf.remoteConfig.createPathIfNotExists", "conf.remoteConfig.configuredPrefix", "conf.remoteConfig.agreementToUseEmptyPrefix"})
@GenerateResourceBundle
@ConfigGroups(Groups.class)
public class RemoteDownloadDSource extends DSource {
   @ConfigDefBean
   public RemoteDownloadConfigBean conf;

   protected Source createSource() {
      return new RemoteDownloadSource(this.conf);
   }
}
