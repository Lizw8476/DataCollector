package com.streamsets.pipeline.stage.webclient.common.description;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.stage.webclient.common.definition.WebClientSetting;
import com.streamsets.pipeline.stage.webclient.common.definition.WebClientSettingRoot;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import java.util.List;

public abstract class WebClientConfigurationBean implements WebClientConfiguration {
   @ConfigDefBean(
      groups = {"RequestData"}
   )
   public WebClientRequestDataConfigurationBean requestData = new WebClientRequestDataConfigurationBean();
   @ConfigDefBean(
      groups = {"ResponseData"}
   )
   public WebClientResponseDataConfigurationBean responseData = new WebClientResponseDataConfigurationBean();

   public WebClientRequestDataConfigurationBean requestData() {
      return this.requestData;
   }

   public WebClientResponseDataConfigurationBean responseData() {
      return this.responseData;
   }

   public String rootSetting(WebClientSetting setting) {
      return setting.getRootedName(WebClientSettingRoot.WEBCLIENT);
   }

   public String rootSetting(WebClientSetting setting, int index) {
      return setting.getRootedName(WebClientSettingRoot.WEBCLIENT, index);
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues) {
      this.connection().init(context, this, issues);
      this.request().init(context, this, issues);
      this.requestData().init(context, this, issues);
      this.response().init(context, this, issues);
      this.responseData().init(context, this, issues);
      this.output().init(context, this, issues);
      return issues;
   }
}
