package com.streamsets.pipeline.stage.processor.mleap;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;

@StageDef(
   version = 1,
   label = "MLeap Evaluator",
   description = "Uses machine learning models stored in MLeap format to generate evaluations, scoring, or classifications of data",
   icon = "mleap.png",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EMR_BATCH},
   upgraderDef = "upgrader/MLeapDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=ask_k44_2ys_cfb"
)
@GenerateResourceBundle
@ConfigGroups(Groups.class)
public class MLeapDProcessor extends DProcessor {
   @ConfigDefBean
   public MLeapProcessorConfigBean conf;

   protected Processor createProcessor() {
      return new MLeapProcessor(this.conf);
   }
}
