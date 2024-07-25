package com.streamsets.pipeline.stage.processor.waitForPipelineCompletion;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import com.streamsets.pipeline.lib.startPipeline.Groups;

/** @deprecated */
@StageDef(
   version = 2,
   label = "Wait for Pipelines",
   description = "Waits for pipelines to complete on Data Collector, Edge, or Transformer",
   icon = "pipeline.png",
   beta = true,
   execution = {ExecutionMode.STANDALONE},
   onlineHelpRefUrl = "index.html?contextID=task_whc_d43_plb",
   upgraderDef = "upgrader/WaitForPipelineCompletionDProcessor.yaml"
)
@Deprecated
@GenerateResourceBundle
@HideConfigs({"conf.tlsConfig.useRemoteKeyStore", "conf.tlsConfig.keyStoreFilePath", "conf.tlsConfig.privateKey", "conf.tlsConfig.certificateChain", "conf.tlsConfig.keyStoreType", "conf.tlsConfig.keyStorePassword", "conf.tlsConfig.keyStoreAlgorithm"})
@ConfigGroups(Groups.class)
public class WaitForPipelineCompletionDProcessor extends DProcessor {
   @ConfigDefBean
   public WaitForPipelineCompletionConfig conf;

   protected Processor createProcessor() {
      return new WaitForPipelineCompletionProcessor(this.conf);
   }
}
