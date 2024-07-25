package com.streamsets.pipeline.stage.destination.http;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;

@StageDef(
   version = 11,
   label = "HTTP Client",
   description = "Uses an HTTP client to write data.",
   icon = "httpclient.png",
   recordsByRef = true,
   onlineHelpRefUrl = "index.html?contextID=task_bdf_fk5_lz",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EDGE, ExecutionMode.EMR_BATCH},
   upgrader = HttpClientTargetUpgrader.class,
   upgraderDef = "upgrader/HttpClientDTarget.yaml"
)
@ConfigGroups(HttpClientTargetGroups.class)
@GenerateResourceBundle
public class HttpClientDTarget extends DTarget {
   @ConfigDefBean
   public HttpClientTargetConfig conf;

   protected Target createTarget() {
      return new HttpClientTarget(this.conf);
   }
}
