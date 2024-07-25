package com.streamsets.pipeline.stage.webclient.common.description;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.stage.destination.lib.DataGeneratorFormatConfig;
import com.streamsets.pipeline.stage.origin.lib.FlowFileDataFormatChooserValues;
import com.streamsets.pipeline.stage.webclient.common.definition.WebClientSetting;
import com.streamsets.pipeline.stage.webclient.common.description.contract.WebClientRequestDataConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientInitialization;
import java.util.List;

public class WebClientRequestDataConfigurationBean implements WebClientInitialization, WebClientRequestDataConfiguration {
   @ConfigDef(
      defaultValue = "JSON",
      description = "Format to use to generate HTTP output data.",
      displayMode = DisplayMode.BASIC,
      displayPosition = -1000,
      group = "RequestData",
      label = "Request Data Format",
      required = true,
      type = Type.MODEL
   )
   @ValueChooserModel(FlowFileDataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDefBean(
      groups = {"RequestData"}
   )
   public DataGeneratorFormatConfig dataFormatConfiguration;

   public DataFormat dataFormat() {
      return this.dataFormat;
   }

   public DataGeneratorFormatConfig dataFormatConfiguration() {
      return this.dataFormatConfiguration;
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues) {
      this.dataFormatConfiguration.init(context, this.dataFormat, "RequestData", configuration.rootSetting(WebClientSetting.requestData_dataFormatConfiguration), issues);
      return issues;
   }
}
