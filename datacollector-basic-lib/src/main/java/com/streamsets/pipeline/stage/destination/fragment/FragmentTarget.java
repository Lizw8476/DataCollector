package com.streamsets.pipeline.stage.destination.fragment;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.lib.fragment.FragmentConfigBean;

@StageDef(
   version = 1,
   label = "Fragment Destination",
   icon = "fragment.png",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EDGE, ExecutionMode.EMR_BATCH},
   onlineHelpRefUrl = ""
)
@HideConfigs(
   preconditions = true,
   onErrorRecord = true
)
@GenerateResourceBundle
public class FragmentTarget extends BaseTarget {
   @ConfigDefBean
   public FragmentConfigBean conf = new FragmentConfigBean();

   public void write(Batch batch) throws StageException {
   }
}
