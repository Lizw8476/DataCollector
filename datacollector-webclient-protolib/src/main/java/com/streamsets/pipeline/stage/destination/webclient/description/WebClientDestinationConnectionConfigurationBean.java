package com.streamsets.pipeline.stage.destination.webclient.description;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.common.description.WebClientConnectionConfigurationBean;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import java.util.List;

public class WebClientDestinationConnectionConfigurationBean extends WebClientConnectionConfigurationBean {
   @ConfigDef(
      defaultValue = "https://",
      description = "Web address (URL) of the request resource.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1010,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      group = "Connection",
      label = "Request Endpoint",
      required = true,
      type = Type.STRING
   )
   public String requestEndpoint;

   public String requestEndpoint() {
      return this.requestEndpoint;
   }

   public String responseEndpoint() {
      throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0066, new Object[0]);
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues) {
      return super.init(context, configuration, issues);
   }
}
