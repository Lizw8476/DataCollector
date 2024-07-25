package com.streamsets.datacollector.creation;

import com.streamsets.datacollector.config.ExecutionModeChooserValues;
import com.streamsets.datacollector.config.PipelineFragmentGroups;
import com.streamsets.datacollector.config.PipelineTestStageChooserValues;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.util.List;
import java.util.Map;

@GenerateResourceBundle
@StageDef(
   version = 2,
   label = "Pipeline Fragment",
   upgrader = PipelineFragmentConfigUpgrader.class,
   onlineHelpRefUrl = "not applicable"
)
@ConfigGroups(PipelineFragmentGroups.class)
public class PipelineFragmentConfigBean implements Stage {
   public static final int VERSION = 2;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Execution Mode",
      defaultValue = "STANDALONE",
      displayPosition = 10
   )
   @ValueChooserModel(ExecutionModeChooserValues.class)
   public ExecutionMode executionMode;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Test Origin",
      description = "Stage used for testing in preview mode.",
      defaultValue = "streamsets-datacollector-dev-lib::com_streamsets_pipeline_stage_devtest_rawdata_RawDataDSource::3",
      displayPosition = 21,
      dependsOn = "executionMode",
      triggeredByValue = {"STANDALONE", "CLUSTER_BATCH", "CLUSTER_YARN_STREAMING", "EDGE", "EMR_BATCH"}
   )
   @ValueChooserModel(PipelineTestStageChooserValues.class)
   public String testOriginStage;
   @ConfigDef(
      required = false,
      defaultValue = "{}",
      type = Type.MAP,
      label = "Parameters",
      displayPosition = 80,
      group = "PARAMETERS"
   )
   public Map<String, Object> constants;

   public List init(Stage.Info info, Stage.Context context) {
      return null;
   }

   public void destroy() {
   }
}
