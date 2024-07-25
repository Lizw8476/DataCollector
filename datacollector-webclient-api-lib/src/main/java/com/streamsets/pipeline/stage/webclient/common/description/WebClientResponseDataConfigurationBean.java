package com.streamsets.pipeline.stage.webclient.common.description;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.stage.origin.lib.FlowFileDataFormatChooserValues;
import com.streamsets.pipeline.stage.webclient.common.definition.WebClientSetting;
import com.streamsets.pipeline.stage.webclient.common.description.contract.WebClientResponseDataConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientInitialization;
import com.streamsets.pipeline.stage.webclient.common.domain.HttpCollectModeValues;
import com.streamsets.pipeline.stage.webclient.common.domain.HttpCollectModeValuesChooser;
import java.util.List;

public class WebClientResponseDataConfigurationBean implements WebClientInitialization, WebClientResponseDataConfiguration {
   @ConfigDef(
      defaultValue = "String",
      description = "Defines how to collect response data.",
      displayMode = DisplayMode.BASIC,
      displayPosition = -1010,
      group = "ResponseData",
      label = "Collect Mode",
      required = true,
      type = Type.MODEL
   )
   @ValueChooserModel(HttpCollectModeValuesChooser.class)
   public HttpCollectModeValues collectMode;
   @ConfigDef(
      defaultValue = "JSON",
      description = "Format to use to parse HTTP input data.",
      displayMode = DisplayMode.BASIC,
      displayPosition = -1000,
      group = "ResponseData",
      label = "Response Data Format",
      required = true,
      type = Type.MODEL
   )
   @ValueChooserModel(FlowFileDataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDefBean(
      groups = {"ResponseData"}
   )
   public ExtendedDataParserFormatConfig dataFormatConfiguration;

   public HttpCollectModeValues collectMode() {
      return this.collectMode;
   }

   public DataFormat dataFormat() {
      return this.dataFormat;
   }

   public ExtendedDataParserFormatConfig dataFormatConfiguration() {
      return this.dataFormatConfiguration;
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues) {
      this.dataFormatConfiguration.init(context, this.dataFormat, "ResponseData", configuration.rootSetting(WebClientSetting.responseData_dataFormatConfiguration), issues);
      return issues;
   }
}
