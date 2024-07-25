package com.streamsets.pipeline.stage.destination.splunk;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.stage.destination.http.HttpClientTargetConfig;

@StageDef(
   version = 5,
   label = "Splunk",
   description = "Writes data to Splunk via its HTTP Collector.",
   icon = "splunk.png",
   recordsByRef = true,
   upgraderDef = "upgrader/SplunkDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_rc1_wqn_xdb",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EMR_BATCH}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class SplunkDTarget extends DTarget {
   @ConfigDefBean
   public SplunkTargetConfig conf;

   protected Target createTarget() {
      return new SplunkTarget(this.conf, new HttpClientTargetConfig());
   }
}
