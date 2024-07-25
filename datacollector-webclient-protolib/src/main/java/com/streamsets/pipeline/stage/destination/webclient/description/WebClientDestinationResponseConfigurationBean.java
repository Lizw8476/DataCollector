package com.streamsets.pipeline.stage.destination.webclient.description;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.stage.webclient.common.description.WebClientResponseConfigurationBean;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import java.util.List;

public class WebClientDestinationResponseConfigurationBean extends WebClientResponseConfigurationBean {
   public List init(Stage.Context context, WebClientConfiguration configuration, List issues) {
      return super.init(context, configuration, issues);
   }
}
