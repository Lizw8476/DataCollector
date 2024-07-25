package com.streamsets.pipeline.stage.executor.remote;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.lib.remote.RemoteConfigBean;

public class RemoteExecutorConfigBean {
   @ConfigDefBean(
      groups = {"REMOTE", "CREDENTIALS"}
   )
   public RemoteConfigBean remoteConfig = new RemoteConfigBean();
   @ConfigDefBean(
      groups = {"ACTION"}
   )
   public PostProcessingFileActionsConfig action = new PostProcessingFileActionsConfig();
}
