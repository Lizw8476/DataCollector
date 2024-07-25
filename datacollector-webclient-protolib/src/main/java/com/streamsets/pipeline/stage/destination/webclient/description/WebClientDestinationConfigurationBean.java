package com.streamsets.pipeline.stage.destination.webclient.description;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.stage.webclient.common.description.WebClientConfigurationBean;
import com.streamsets.pipeline.stage.webclient.common.description.WebClientConnectionConfigurationBean;
import com.streamsets.pipeline.stage.webclient.common.description.WebClientOutputConfigurationBean;
import com.streamsets.pipeline.stage.webclient.common.description.WebClientRequestConfigurationBean;
import com.streamsets.pipeline.stage.webclient.common.description.WebClientResponseConfigurationBean;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import java.util.List;

public class WebClientDestinationConfigurationBean extends WebClientConfigurationBean {
   @ConfigDefBean(
      groups = {"Connection"}
   )
   public WebClientDestinationConnectionConfigurationBean connection = new WebClientDestinationConnectionConfigurationBean();
   @ConfigDefBean(
      groups = {"Request"}
   )
   public WebClientDestinationRequestConfigurationBean request = new WebClientDestinationRequestConfigurationBean();
   @ConfigDefBean(
      groups = {"Response"}
   )
   public WebClientDestinationResponseConfigurationBean response = new WebClientDestinationResponseConfigurationBean();
   @ConfigDefBean(
      groups = {"Output"}
   )
   public WebClientDestinationOutputConfigurationBean output = new WebClientDestinationOutputConfigurationBean();

   public WebClientConnectionConfigurationBean connection() {
      return this.connection;
   }

   public WebClientRequestConfigurationBean request() {
      return this.request;
   }

   public WebClientResponseConfigurationBean response() {
      return this.response;
   }

   public WebClientOutputConfigurationBean output() {
      return this.output;
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues) {
      return super.init(context, configuration, issues);
   }
}
