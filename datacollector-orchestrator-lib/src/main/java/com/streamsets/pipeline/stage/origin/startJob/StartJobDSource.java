package com.streamsets.pipeline.stage.origin.startJob;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DSource;
import com.streamsets.pipeline.lib.startJob.Groups;
import com.streamsets.pipeline.lib.startJob.StartJobConfig;

@StageDef(
   version = 12,
   label = "Start Jobs",
   description = "Starts Control Hub jobs",
   icon = "job.png",
   recordsByRef = true,
   execution = {ExecutionMode.STANDALONE},
   onlineHelpRefUrl = "index.html?contextID=task_mmx_1n3_plb",
   upgraderDef = "upgrader/StartJobDSource.yaml",
   tags = {"Start", "Jobs", "StreamSets", "SAG", "SoftwareAG", "Platform"}
)
@GenerateResourceBundle
@HideConfigs({"conf.controlHubConfig.connection.tlsConfig.useRemoteKeyStore", "conf.controlHubConfig.connection.tlsConfig.keyStoreFilePath", "conf.controlHubConfig.connection.tlsConfig.privateKey", "conf.controlHubConfig.connection.tlsConfig.certificateChain", "conf.controlHubConfig.connection.tlsConfig.keyStoreType", "conf.controlHubConfig.connection.tlsConfig.keyStorePassword", "conf.controlHubConfig.connection.tlsConfig.keyStoreAlgorithm", "conf.controlHubConfig.client.requestLoggingConfig.enableRequestLogging", "conf.controlHubConfig.client.requestLoggingConfig.logLevel", "conf.controlHubConfig.client.requestLoggingConfig.verbosity", "conf.controlHubConfig.client.requestLoggingConfig.maxEntitySize", "conf.controlHubConfig.client.numThreads"})
@ConfigGroups(Groups.class)
public class StartJobDSource extends DSource {
   @ConfigDefBean
   public StartJobConfig conf;

   protected Source createSource() {
      return new StartJobSource(this.conf);
   }
}
