package com.streamsets.pipeline.stage.processor.startPipeline;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import com.streamsets.pipeline.lib.startPipeline.Groups;
import com.streamsets.pipeline.lib.startPipeline.StartPipelineConfig;

/** @deprecated */
@StageDef(
   version = 4,
   label = "Start Pipelines",
   description = "Starts pipelines on Data Collector, Edge, or Transformer",
   icon = "pipeline.png",
   beta = true,
   execution = {ExecutionMode.STANDALONE},
   onlineHelpRefUrl = "index.html?contextID=task_yh1_wxr_2jb",
   upgrader = StartPipelineDProcessorUpgrader.class,
   upgraderDef = "upgrader/StartPipelineDProcessor.yaml"
)
@Deprecated
@GenerateResourceBundle
@HideConfigs({"conf.tlsConfig.useRemoteKeyStore", "conf.tlsConfig.keyStoreFilePath", "conf.tlsConfig.privateKey", "conf.tlsConfig.certificateChain", "conf.tlsConfig.keyStoreType", "conf.tlsConfig.keyStorePassword", "conf.tlsConfig.keyStoreAlgorithm"})
@ConfigGroups(Groups.class)
public class StartPipelineDProcessor extends DProcessor {
   @ConfigDefBean
   public StartPipelineConfig conf;

   protected Processor createProcessor() {
      return new StartPipelineProcessor(this.conf);
   }
}
