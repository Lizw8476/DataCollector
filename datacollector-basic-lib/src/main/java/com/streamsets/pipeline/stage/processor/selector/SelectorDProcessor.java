package com.streamsets.pipeline.stage.processor.selector;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.PredicateModel;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageBehaviorFlags;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import java.util.List;

@StageDef(
   version = 1,
   label = "Stream Selector",
   description = "Passes records to streams based on conditions",
   icon = "laneSelector.png",
   outputStreams = StageDef.VariableOutputStreams.class,
   outputStreamsDrivenByConfig = "lanePredicates",
   flags = {StageBehaviorFlags.PASSTHROUGH},
   upgraderDef = "upgrader/SelectorDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_iss_2zx_wq",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EDGE, ExecutionMode.EMR_BATCH}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class SelectorDProcessor extends DProcessor {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Condition",
      description = "Records that match the condition pass to the stream",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "CONDITIONS",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, TimeNowEL.class}
   )
   @PredicateModel
   public List lanePredicates;

   protected Processor createProcessor() {
      return new SelectorProcessor(this.lanePredicates);
   }
}
