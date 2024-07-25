package com.streamsets.pipeline.stage.origin.fragment;

import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.BaseSource;
import com.streamsets.pipeline.lib.fragment.FragmentConfigBean;

@GenerateResourceBundle
@StageDef(
   version = 1,
   label = "Fragment Origin",
   icon = "fragment.png",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EDGE},
   onlineHelpRefUrl = ""
)
@HideConfigs(
   preconditions = true,
   onErrorRecord = true
)
public class FragmentSource extends BaseSource {
   @ConfigDefBean
   public FragmentConfigBean conf = new FragmentConfigBean();

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) {
      return null;
   }
}
