package com.streamsets.pipeline.stage.processor.controlHub;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;

@StageDef(
   version = 6,
   label = "Control Hub API",
   description = "Calls a Control Hub API",
   icon = "streamsets.png",
   execution = {ExecutionMode.STANDALONE},
   onlineHelpRefUrl = "index.html?contextID=task_oqs_4tr_2jb",
   upgraderDef = "upgrader/ControlHubApiDProcessor.yaml"
)
@HideConfigs({"conf.controlHubConfig.numberOfRetries", "conf.controlHubConfig.retryInterval"})
@GenerateResourceBundle
@ConfigGroups(Groups.class)
public class ControlHubApiDProcessor extends DProcessor {
   @ConfigDefBean
   public ControlHubApiConfig conf;

   protected Processor createProcessor() {
      return new ControlHubApiProcessor(this.conf);
   }
}
