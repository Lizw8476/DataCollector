package com.streamsets.pipeline.stage.processor.fragment;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.lib.fragment.FragmentConfigBean;

@GenerateResourceBundle
@StageDef(
   version = 1,
   label = "Fragment Processor",
   icon = "fragment.png",
   outputStreams = StageDef.VariableOutputStreams.class,
   outputStreamsDrivenByConfig = "conf.fragmentId",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EDGE, ExecutionMode.EMR_BATCH},
   onlineHelpRefUrl = ""
)
@HideConfigs(
   preconditions = true,
   onErrorRecord = true
)
public class FragmentProcessor extends BaseFragmentIdentityProcessor {
   @ConfigDefBean
   public FragmentConfigBean conf = new FragmentConfigBean();
}
