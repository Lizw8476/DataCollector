package com.streamsets.pipeline.stage.processor.tensorflow;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;

@StageDef(
   version = 1,
   label = "TensorFlow Evaluator",
   description = "Uses TensorFlow models to generate predictions or classifications of data",
   icon = "tensorflow.png",
   producesEvents = true,
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EDGE},
   upgraderDef = "upgrader/TensorFlowDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_fr5_gsh_z2b"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class TensorFlowDProcessor extends DProcessor {
   @ConfigDefBean
   public TensorFlowConfigBean conf;

   protected Processor createProcessor() {
      return new TensorFlowProcessor(this.conf);
   }
}
