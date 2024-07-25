package com.streamsets.pipeline.stage.processor.waitForJobCompletion;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import com.streamsets.pipeline.lib.startJob.Groups;

@StageDef(
   version = 7,
   label = "Wait for Jobs",
   description = "Waits for Control Hub jobs to complete",
   icon = "job.png",
   execution = {ExecutionMode.STANDALONE},
   onlineHelpRefUrl = "index.html?contextID=task_rlz_yn3_plb",
   upgraderDef = "upgrader/WaitForJobCompletionDProcessor.yaml"
)
@GenerateResourceBundle
@HideConfigs({"conf.controlHubConfig.connection.tlsConfig.useRemoteKeyStore", "conf.controlHubConfig.connection.tlsConfig.keyStoreFilePath", "conf.controlHubConfig.connection.tlsConfig.privateKey", "conf.controlHubConfig.connection.tlsConfig.certificateChain", "conf.controlHubConfig.connection.tlsConfig.keyStoreType", "conf.controlHubConfig.connection.tlsConfig.keyStorePassword", "conf.controlHubConfig.connection.tlsConfig.keyStoreAlgorithm", "conf.controlHubConfig.client.requestLoggingConfig.enableRequestLogging", "conf.controlHubConfig.client.requestLoggingConfig.logLevel", "conf.controlHubConfig.client.requestLoggingConfig.verbosity", "conf.controlHubConfig.client.requestLoggingConfig.maxEntitySize", "conf.controlHubConfig.client.numThreads"})
@ConfigGroups(Groups.class)
public class WaitForJobCompletionDProcessor extends DProcessor {
   @ConfigDefBean
   public WaitForJobCompletionConfig conf;

   protected Processor createProcessor() {
      return new WaitForJobCompletionProcessor(this.conf);
   }
}
