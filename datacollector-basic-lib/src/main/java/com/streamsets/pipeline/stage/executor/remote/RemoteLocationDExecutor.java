package com.streamsets.pipeline.stage.executor.remote;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.Executor;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DExecutor;

@StageDef(
   version = 4,
   label = "SFTP/FTP/FTPS Client",
   description = "Run event based task on SFTP/FTP/FTPS Client specified on URL",
   icon = "sftp-client.png",
   execution = {ExecutionMode.STANDALONE},
   upgraderDef = "upgrader/RemoteLocationDExecutor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_s1r_vjd_hlb",
   tags = {"FTP", "FTPS", "SFTP", "Secure", "File", "Transfer", "Protocol"}
)
@HideConfigs({"conf.remoteConfig.disableReadAheadStream", "conf.remoteConfig.createPathIfNotExists", "conf.remoteConfig.configuredPrefix", "conf.remoteConfig.agreementToUseEmptyPrefix"})
@GenerateResourceBundle
@ConfigGroups(Groups.class)
public class RemoteLocationDExecutor extends DExecutor {
   @ConfigDefBean
   public RemoteExecutorConfigBean conf;

   protected Executor createExecutor() {
      return new RemoteLocationExecutor(this.conf);
   }
}
