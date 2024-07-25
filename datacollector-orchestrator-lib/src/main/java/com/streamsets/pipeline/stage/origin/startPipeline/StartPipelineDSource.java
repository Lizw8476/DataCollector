package com.streamsets.pipeline.stage.origin.startPipeline;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DSource;
import com.streamsets.pipeline.lib.startPipeline.Groups;
import com.streamsets.pipeline.lib.startPipeline.StartPipelineConfig;

/** @deprecated */
@StageDef(
   version = 4,
   label = "Start Pipelines",
   description = "Starts pipelines on Data Collector, Edge, or Transformer",
   icon = "pipeline.png",
   recordsByRef = true,
   beta = true,
   execution = {ExecutionMode.STANDALONE},
   onlineHelpRefUrl = "index.html?contextID=task_nvq_1rr_2jb",
   upgrader = StartPipelineDSourceUpgrader.class,
   upgraderDef = "upgrader/StartPipelineDSource.yaml"
)
@Deprecated
@GenerateResourceBundle
@HideConfigs({"conf.tlsConfig.useRemoteKeyStore", "conf.tlsConfig.keyStoreFilePath", "conf.tlsConfig.privateKey", "conf.tlsConfig.certificateChain", "conf.tlsConfig.keyStoreType", "conf.tlsConfig.keyStorePassword", "conf.tlsConfig.keyStoreAlgorithm"})
@ConfigGroups(Groups.class)
public class StartPipelineDSource extends DSource {
   @ConfigDefBean
   public StartPipelineConfig conf;

   protected Source createSource() {
      return new StartPipelineSource(this.conf);
   }
}
