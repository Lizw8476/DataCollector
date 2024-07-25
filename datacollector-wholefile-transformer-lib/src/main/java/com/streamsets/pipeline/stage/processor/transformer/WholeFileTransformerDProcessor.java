package com.streamsets.pipeline.stage.processor.transformer;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;

@StageDef(
   version = 1,
   label = "Whole File Transformer",
   description = "Transforms whole file data to a different data format",
   execution = {ExecutionMode.STANDALONE},
   icon = "whole_file_transformer.png",
   upgraderDef = "upgrader/WholeFileTransformerDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_jzd_dz4_l2b"
)
@GenerateResourceBundle
@ConfigGroups(Groups.class)
public class WholeFileTransformerDProcessor extends DProcessor {
   @ConfigDefBean
   public JobConfig jobConfig;

   protected Processor createProcessor() {
      return new WholeFileTransformerProcessor(this.jobConfig);
   }
}
