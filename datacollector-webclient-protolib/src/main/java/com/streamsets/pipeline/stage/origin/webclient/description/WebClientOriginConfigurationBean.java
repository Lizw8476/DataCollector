package com.streamsets.pipeline.stage.origin.webclient.description;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.stage.webclient.common.description.WebClientConfigurationBean;
import com.streamsets.pipeline.stage.webclient.common.description.WebClientConnectionConfigurationBean;
import com.streamsets.pipeline.stage.webclient.common.description.WebClientOutputConfigurationBean;
import com.streamsets.pipeline.stage.webclient.common.description.WebClientRequestConfigurationBean;
import com.streamsets.pipeline.stage.webclient.common.description.WebClientResponseConfigurationBean;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import java.util.List;

public class WebClientOriginConfigurationBean extends WebClientConfigurationBean {
   @ConfigDefBean(
      groups = {"Connection"}
   )
   public WebClientOriginConnectionConfigurationBean connection = new WebClientOriginConnectionConfigurationBean();
   @ConfigDefBean(
      groups = {"Request"}
   )
   public WebClientOriginRequestConfigurationBean request = new WebClientOriginRequestConfigurationBean();
   @ConfigDefBean(
      groups = {"Response"}
   )
   public WebClientOriginResponseConfigurationBean response = new WebClientOriginResponseConfigurationBean();
   @ConfigDefBean(
      groups = {"Output"}
   )
   public WebClientOriginOutputConfigurationBean output = new WebClientOriginOutputConfigurationBean();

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
