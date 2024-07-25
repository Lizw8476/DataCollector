package com.streamsets.pipeline.stage.origin.http;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DSource;

@StageDef(
   version = 24,
   label = "HTTP Client",
   description = "Uses an HTTP client to read records from an URL.",
   icon = "httpclient.png",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.EDGE},
   resetOffset = true,
   recordsByRef = false,
   upgrader = HttpClientSourceUpgrader.class,
   upgraderDef = "upgrader/HttpClientDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_akl_rkz_5r",
   tags = {"HTTP", "HTTPS", "API", "REST", "Client"}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class HttpClientDSource extends DSource {
   @ConfigDefBean
   public HttpClientConfigBean conf;

   protected Source createSource() {
      return new HttpClientSource(this.conf);
   }
}
