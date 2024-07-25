package com.streamsets.pipeline.stage.processor.webclient.description;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import com.streamsets.pipeline.stage.processor.webclient.definition.WebClientProcessor;
import com.streamsets.pipeline.stage.webclient.common.definition.WebClientGroup;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientInitialization;
import java.util.List;

@StageDef(
   version = 1,
   label = "Web Client",
   description = "Processor to execute HTTP/S requests",
   icon = "web_client_processor.png",
   onlineHelpRefUrl = "",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   resetOffset = true,
   producesEvents = true,
   eventDefs = {},
   upgraderDef = "com/streamsets/pipeline/stage/processor/webclient/definition/upgrader/WebClientProcessor.yaml"
)
@GenerateResourceBundle
@ConfigGroups(WebClientGroup.class)
@HideConfigs({"configuration.output.placeholder"})
public class WebClientDProcessor extends DProcessor implements WebClientInitialization {
   @ConfigDefBean
   public WebClientProcessorConfigurationBean configuration;

   protected Processor createProcessor() {
      return new WebClientProcessor(this.configuration());
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues) {
      return configuration.init(context, configuration, issues);
   }

   public WebClientConfiguration configuration() {
      return this.configuration;
   }
}
