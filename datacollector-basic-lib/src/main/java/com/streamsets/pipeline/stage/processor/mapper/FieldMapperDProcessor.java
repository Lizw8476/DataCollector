package com.streamsets.pipeline.stage.processor.mapper;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;

@StageDef(
   version = 2,
   label = "Field Mapper",
   description = "Maps fields in records based on expressions. Operates on field paths, names, or values.",
   icon = "iconfinder_thefreeforty_map_1243687.png",
   upgrader = FieldMapperProcessorUpgrader.class,
   upgraderDef = "upgrader/FieldMapperDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_f2j_g2q_xgb",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EMR_BATCH}
)

@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class FieldMapperDProcessor extends DProcessor {
   @ConfigDefBean
   public FieldMapperProcessorConfig fieldMapperConfig;

   protected Processor createProcessor() {
      return new FieldMapperProcessor(this.fieldMapperConfig);
   }
}
