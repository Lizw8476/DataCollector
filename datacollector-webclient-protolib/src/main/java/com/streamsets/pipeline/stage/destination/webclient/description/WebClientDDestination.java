package com.streamsets.pipeline.stage.destination.webclient.description;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.stage.destination.webclient.definition.WebClientDestination;
import com.streamsets.pipeline.stage.webclient.common.definition.WebClientGroup;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientInitialization;
import java.util.List;

@StageDef(
   version = 1,
   label = "Web Client",
   description = "Destination to execute HTTP/s requests",
   icon = "web_client_destination.png",
   onlineHelpRefUrl = "",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   resetOffset = true,
   producesEvents = true,
   eventDefs = {},
   upgraderDef = "com/streamsets/pipeline/stage/destination/webclient/definition/upgrader/WevClientDestination.yaml"
)
@GenerateResourceBundle
@ConfigGroups(WebClientGroup.class)
@HideConfigs({"configuration.output.placeholder"})
public class WebClientDDestination extends DTarget implements WebClientInitialization {
   @ConfigDefBean
   public WebClientDestinationConfigurationBean configuration;

   protected Target createTarget() {
      return new WebClientDestination(this.configuration());
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues) {
      return configuration.init(context, configuration, issues);
   }

   public WebClientConfiguration configuration() {
      return this.configuration;
   }
}
