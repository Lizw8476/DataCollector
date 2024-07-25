package com.streamsets.pipeline.stage.processor.aggregation;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageBehaviorFlags;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;

@StageDef(
   version = 2,
   label = "Windowing Aggregator",
   description = "Aggregates data that arrives within a window of time",
   icon = "aggregation.png",
   producesEvents = true,
   onlineHelpRefUrl = "index.html?contextID=task_bd3_vvm_5bb",
   flags = {StageBehaviorFlags.PASSTHROUGH},
   upgrader = AggregationProcessorUpgrader.class,
   upgraderDef = "upgrader/AggregationDProcessor.yaml"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class AggregationDProcessor extends DProcessor {
   @ConfigDefBean
   public AggregationConfigBean config;

   protected Processor createProcessor() {
      return new AggregationProcessor(this.config);
   }
}
