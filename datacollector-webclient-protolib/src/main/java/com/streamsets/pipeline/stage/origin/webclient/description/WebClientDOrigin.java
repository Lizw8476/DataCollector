package com.streamsets.pipeline.stage.origin.webclient.description;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;
import com.streamsets.pipeline.stage.origin.webclient.definition.WebClientOrigin;
import com.streamsets.pipeline.stage.webclient.common.definition.WebClientGroup;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientInitialization;
import java.util.List;

@StageDef(
   version = 1,
   label = "Web Client",
   description = "Origin to execute HTTP/S requests",
   icon = "web_client_origin.png",
   onlineHelpRefUrl = "",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   resetOffset = true,
   producesEvents = true,
   eventDefs = {},
   upgraderDef = "com/streamsets/pipeline/stage/origin/webclient/definition/upgrader/WebClientOrigin.yaml"
)
@GenerateResourceBundle
@ConfigGroups(WebClientGroup.class)
@HideConfigs({"configuration.output.placeholder"})
public class WebClientDOrigin extends DPushSource implements WebClientInitialization {
   @ConfigDefBean
   public WebClientOriginConfigurationBean configuration;

   protected PushSource createPushSource() {
      return new WebClientOrigin(this.configuration());
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues) {
      return configuration.init(context, configuration, issues);
   }

   public WebClientConfiguration configuration() {
      return this.configuration;
   }
}
