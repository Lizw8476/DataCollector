package com.streamsets.pipeline.stage.webclient.common.description.feature;

import com.streamsets.pipeline.stage.webclient.common.definition.WebClientSetting;
import com.streamsets.pipeline.stage.webclient.common.description.WebClientConnectionConfigurationBean;
import com.streamsets.pipeline.stage.webclient.common.description.WebClientOutputConfigurationBean;
import com.streamsets.pipeline.stage.webclient.common.description.WebClientRequestConfigurationBean;
import com.streamsets.pipeline.stage.webclient.common.description.WebClientRequestDataConfigurationBean;
import com.streamsets.pipeline.stage.webclient.common.description.WebClientResponseConfigurationBean;
import com.streamsets.pipeline.stage.webclient.common.description.contract.WebClientResponseDataConfiguration;

public interface WebClientConfiguration extends WebClientInitialization {
   String rootSetting(WebClientSetting var1);

   String rootSetting(WebClientSetting var1, int var2);

   WebClientConnectionConfigurationBean connection();

   WebClientRequestConfigurationBean request();

   WebClientRequestDataConfigurationBean requestData();

   WebClientResponseConfigurationBean response();

   WebClientResponseDataConfiguration responseData();

   WebClientOutputConfigurationBean output();
}
